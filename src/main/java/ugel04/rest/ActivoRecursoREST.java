package ugel04.rest;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ugel04.modelo.ActivoDTO;
import ugel04.servicio.ActivoServicio;

@Path("/activos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ActivoRecursoREST {

    private final ActivoServicio servicio = new ActivoServicio();

    // get de api y activos 
    @GET
    public Response listar(
            @QueryParam("q") String q,
            @QueryParam("estado") String estado,
            @QueryParam("distrito") String distrito) {
        try {
            List<ActivoDTO> lista = servicio.buscar(q, estado, distrito);
            return Response.ok(lista).build();
        } catch (SQLException e) {
            return respuestaError(Response.Status.INTERNAL_SERVER_ERROR, "Error de base de datos: " + e.getMessage());
        }
    }

    // get id
    @GET
    @Path("/{id}")
    public Response obtenerPorId(@PathParam("id") int id) {
        try {
            ActivoDTO activo = servicio.buscarPorId(id);
            if (activo == null) {
                return respuestaError(Response.Status.NOT_FOUND, "No se encontró el activo con ID " + id);
            }
            return Response.ok(activo).build();
        } catch (SQLException e) {
            return respuestaError(Response.Status.INTERNAL_SERVER_ERROR, "Error de base de datos: " + e.getMessage());
        }
    }

    // post api y activos
    @POST
    public Response crear(ActivoDTO activo) {
        try {
            servicio.registrar(activo);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("mensaje", "Activo registrado correctamente.");
            body.put("activo", activo);
            return Response.status(Response.Status.CREATED).entity(body).build();

        } catch (IllegalArgumentException e) {
            return respuestaError(Response.Status.BAD_REQUEST, e.getMessage());
        } catch (SQLIntegrityConstraintViolationException e) {
            return respuestaError(Response.Status.CONFLICT,
                    "Conflicto de integridad: el código patrimonial o número de serie ya existe.");
        } catch (SQLException e) {
            return respuestaError(Response.Status.INTERNAL_SERVER_ERROR, "Error de base de datos: " + e.getMessage());
        }
    }

    // put api y activos id
    @PUT
    @Path("/{id}")
    public Response actualizar(@PathParam("id") int id, ActivoDTO activo) {
        try {
            if (servicio.buscarPorId(id) == null) {
                return respuestaError(Response.Status.NOT_FOUND, "No se encontró el activo con ID " + id);
            }
            if (activo == null) {
                return respuestaError(Response.Status.BAD_REQUEST, "El cuerpo JSON de la petición es obligatorio.");
            }
            activo.setIdActivo(id);
            servicio.actualizar(activo);

            ActivoDTO actualizado = servicio.buscarPorId(id);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("mensaje", "Activo actualizado correctamente.");
            body.put("activo", actualizado);
            return Response.ok(body).build();

        } catch (IllegalArgumentException e) {
            return respuestaError(Response.Status.BAD_REQUEST, e.getMessage());
        } catch (SQLIntegrityConstraintViolationException e) {
            return respuestaError(Response.Status.CONFLICT,
                    "Conflicto de integridad: el código patrimonial o número de serie ya existe.");
        } catch (SQLException e) {
            return respuestaError(Response.Status.INTERNAL_SERVER_ERROR, "Error de base de datos: " + e.getMessage());
        }
    }

    // delete api y activos id
    @DELETE
    @Path("/{id}")
    public Response eliminar(@PathParam("id") int id, @QueryParam("motivo") String motivo) {
        try {
            if (servicio.buscarPorId(id) == null) {
                return respuestaError(Response.Status.NOT_FOUND, "No se encontró el activo con ID " + id);
            }
            String motivoFinal = (motivo == null || motivo.trim().isEmpty())
                    ? "Baja lógica ejecutada vía API REST"
                    : motivo.trim();

            servicio.darDeBaja(id, motivoFinal);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("mensaje", "Activo dado de baja correctamente.");
            body.put("idActivo", id);
            body.put("estado", "De Baja");
            return Response.ok(body).build();

        } catch (IllegalArgumentException e) {
            return respuestaError(Response.Status.BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            return respuestaError(Response.Status.INTERNAL_SERVER_ERROR, "Error de base de datos: " + e.getMessage());
        }
    }

    private Response respuestaError(Response.Status status, String mensaje) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("error", mensaje);
        error.put("codigoHttp", status.getStatusCode());
        return Response.status(status).entity(error).build();
    }
}