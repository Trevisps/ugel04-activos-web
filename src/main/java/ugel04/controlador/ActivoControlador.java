package ugel04.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import ugel04.modelo.ActivoDTO;
import ugel04.modelo.InstitucionDTO;
import ugel04.servicio.ActivoServicio;

@WebServlet(name = "ActivoControlador", urlPatterns = {"/activos"})
public class ActivoControlador extends HttpServlet {

    private final ActivoServicio servicio = new ActivoServicio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        HttpSession sesion = request.getSession();
        request.setAttribute("mensajeOk", sesion.getAttribute("mensajeOk"));
        request.setAttribute("mensajeError", sesion.getAttribute("mensajeError"));
        sesion.removeAttribute("mensajeOk");
        sesion.removeAttribute("mensajeError");

        String texto = leer(request, "q");
        String estado = leer(request, "estado");
        String distrito = leer(request, "distrito");

        List<ActivoDTO> todos = new ArrayList<>();
        List<ActivoDTO> activos = new ArrayList<>();
        List<InstitucionDTO> instituciones = new ArrayList<>();

        try {
            todos = servicio.listarTodos();
            instituciones = servicio.listarInstituciones();
            activos = servicio.buscar(texto, estado, distrito);
        } catch (SQLException e) {
            request.setAttribute("mensajeError", "Error al consultar la base de datos: " + e.getMessage());
        }

        Map<String, Integer> kpis = servicio.calcularKpis(todos);

        request.setAttribute("activos", activos);
        request.setAttribute("instituciones", instituciones);
        request.setAttribute("totalActivos", kpis.get("totalActivos"));
        request.setAttribute("enAlmacen", kpis.get("enAlmacen"));
        request.setAttribute("asignados", kpis.get("asignados"));
        request.setAttribute("mantenimientoBaja", kpis.get("mantenimientoBaja"));
        request.setAttribute("listaEstados", servicio.getListaEstados());
        request.setAttribute("listaDistritos", servicio.getListaDistritos());
        request.setAttribute("listaTipos", servicio.getListaTipos());
        request.setAttribute("filtroTexto", texto);
        request.setAttribute("filtroEstado", estado);
        request.setAttribute("filtroDistrito", distrito);

        request.getRequestDispatcher("/inicio.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession sesion = request.getSession();
        String accion = leer(request, "accion");

        try {
            if ("registrar".equals(accion)) {
                ActivoDTO activo = mapearFormulario(request);
                servicio.registrar(activo);
                sesion.setAttribute("mensajeOk", "Activo " + activo.getCodigoPatrimonial() + " registrado correctamente.");

            } else if ("actualizar".equals(accion)) {
                ActivoDTO activo = mapearFormulario(request);
                activo.setIdActivo(aEntero(leer(request, "idActivo")));
                servicio.actualizar(activo);
                sesion.setAttribute("mensajeOk", "Activo " + activo.getCodigoPatrimonial() + " actualizado correctamente.");

            } else if ("darBaja".equals(accion)) {
                int id = aEntero(leer(request, "idActivo"));
                String motivo = leer(request, "motivoBaja");
                servicio.darDeBaja(id, motivo);
                sesion.setAttribute("mensajeOk", "El activo fue dado de baja correctamente.");

            } else {
                throw new IllegalArgumentException("Acción no reconocida.");
            }

        } catch (IllegalArgumentException e) {
            sesion.setAttribute("mensajeError", e.getMessage());
        } catch (SQLIntegrityConstraintViolationException e) {
            String detalle = String.valueOf(e.getMessage());
            if (detalle.contains("codigo_patrimonial")) {
                sesion.setAttribute("mensajeError", "Ya existe un activo con ese código patrimonial.");
            } else if (detalle.contains("numero_serie")) {
                sesion.setAttribute("mensajeError", "Ya existe un activo con ese número de serie.");
            } else {
                sesion.setAttribute("mensajeError", "No se pudo guardar: " + detalle);
            }
        } catch (SQLException e) {
            sesion.setAttribute("mensajeError", "Error en la base de datos: " + e.getMessage());
        }

        response.sendRedirect(request.getContextPath() + "/activos");
    }

    private ActivoDTO mapearFormulario(HttpServletRequest request) {
        ActivoDTO a = new ActivoDTO();
        a.setCodigoPatrimonial(leer(request, "codigoPatrimonial"));
        a.setTipoEquipo(leer(request, "tipoEquipo"));
        a.setMarca(leer(request, "marca"));
        a.setModelo(leer(request, "modelo"));
        a.setNumeroSerie(leer(request, "numeroSerie"));
        a.setAccesorios(leer(request, "accesorios"));
        a.setObservaciones(leer(request, "observaciones"));
        a.setEstado(leer(request, "estado"));

        int idIe = aEntero(leer(request, "idIeAsignada"));
        a.setIdIeAsignada(idIe > 0 ? idIe : null);
        return a;
    }

    private String leer(HttpServletRequest request, String nombre) {
        String valor = request.getParameter(nombre);
        return valor == null ? "" : valor.trim();
    }

    private int aEntero(String texto) {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}