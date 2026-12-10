package ugel04.servicio;

import java.io.Serializable;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import ugel04.dao.ActivoDAO;
import ugel04.dao.IActivoDAO;
import ugel04.modelo.ActivoDTO;
import ugel04.modelo.InstitucionDTO;

public class ActivoServicio implements Serializable {

    private static final long serialVersionUID = 1L;

    private final IActivoDAO dao = new ActivoDAO();

    public List<ActivoDTO> listarTodos() throws SQLException {
        return dao.listar();
    }

    public ActivoDTO buscarPorId(int idActivo) throws SQLException {
        if (idActivo <= 0) {
            return null;
        }
        return dao.buscarPorId(idActivo);
    }

    public List<ActivoDTO> buscar(String texto, String estado, String distrito) throws SQLException {
        String q = texto == null ? "" : texto.trim();
        String est = estado == null ? "" : estado.trim();
        String dist = distrito == null ? "" : distrito.trim();

        if (q.isEmpty() && est.isEmpty() && dist.isEmpty()) {
            return dao.listar();
        }
        return dao.buscar(q, est, dist);
    }

    public List<InstitucionDTO> listarInstituciones() throws SQLException {
        return dao.listarInstituciones();
    }

    public void registrar(ActivoDTO activo) throws SQLException {
        validarYNormalizar(activo);
        dao.insertar(activo);
    }

    public void actualizar(ActivoDTO activo) throws SQLException {
        if (activo == null || activo.getIdActivo() <= 0) {
            throw new IllegalArgumentException("No se indicó el ID del activo a actualizar.");
        }
        validarYNormalizar(activo);
        dao.actualizar(activo);
    }

    public void darDeBaja(int idActivo, String motivo) throws SQLException {
        if (idActivo <= 0) {
            throw new IllegalArgumentException("No se indicó el ID del activo a dar de baja.");
        }
        String motivoLimpio = motivo == null ? "" : motivo.trim();
        if (motivoLimpio.isEmpty()) {
            throw new IllegalArgumentException("Debe indicar el motivo o el N.° de Resolución Directoral.");
        }

        ActivoDTO existente = dao.buscarPorId(idActivo);
        if (existente == null) {
            throw new IllegalArgumentException("El activo indicado no existe.");
        }
        if ("De Baja".equals(existente.getEstado())) {
            throw new IllegalArgumentException("El activo ya se encuentra en estado De Baja.");
        }

        String observacion = motivoLimpio.startsWith("Baja:") ? motivoLimpio : "Baja: " + motivoLimpio;
        if (observacion.length() > 255) {
            observacion = observacion.substring(0, 255);
        }
        dao.darDeBaja(idActivo, observacion);
    }

    // reglas
    public void validarYNormalizar(ActivoDTO a) {
        if (a == null) {
            throw new IllegalArgumentException("Los datos del activo son obligatorios.");
        }

        // RN-01 formato de codigo patrimonal
        String codigo = limpiar(a.getCodigoPatrimonial());
        if (!codigo.matches("7408-[0-9]{4}-[0-9]{4}")) {
            throw new IllegalArgumentException("El código patrimonial debe tener el formato 7408-XXXX-XXXX.");
        }
        a.setCodigoPatrimonial(codigo);

        // RN-02 tipo de equipo y categori
        String tipo = limpiar(a.getTipoEquipo());
        String categoria = obtenerCategoria(tipo);
        if (categoria.isEmpty()) {
            throw new IllegalArgumentException("Seleccione un tipo de equipo válido.");
        }
        a.setTipoEquipo(tipo);
        a.setCategoria(categoria);

        // RN-03 campo por defecto
        String marca = limpiar(a.getMarca());
        if (marca.isEmpty()) {
            throw new IllegalArgumentException("El campo Marca es obligatorio.");
        }
        a.setMarca(marca);

        String modelo = limpiar(a.getModelo());
        if (modelo.isEmpty()) {
            throw new IllegalArgumentException("El campo Modelo es obligatorio.");
        }
        a.setModelo(modelo);

        String serie = limpiar(a.getNumeroSerie());
        if (serie.isEmpty()) {
            throw new IllegalArgumentException("El campo N.° de serie es obligatorio.");
        }
        a.setNumeroSerie(serie);

        String accesorios = limpiar(a.getAccesorios());
        a.setAccesorios(accesorios.isEmpty() ? "Sin accesorios" : accesorios);

        String observaciones = limpiar(a.getObservaciones());
        a.setObservaciones(observaciones.isEmpty() ? "Operativo sin observaciones" : observaciones);

        // RN-04 estado valido y coherencia
        String estado = limpiar(a.getEstado());
        if (!getListaEstados().contains(estado)) {
            throw new IllegalArgumentException("Seleccione un estado válido.");
        }
        a.setEstado(estado);

        if (requiereColegio(estado)) {
            if (a.getIdIeAsignada() == null || a.getIdIeAsignada() <= 0) {
                throw new IllegalArgumentException("El estado '" + estado + "' exige elegir una Institución Educativa.");
            }
        } else {
            a.setIdIeAsignada(null);
        }
    }

    public Map<String, Integer> calcularKpis(List<ActivoDTO> todos) {
        int enAlmacen = 0;
        int asignados = 0;
        int mantenimientoBaja = 0;

        for (ActivoDTO a : todos) {
            String e = a.getEstado();
            if ("En Almacén".equals(e)) {
                enAlmacen++;
            } else if ("Asignado".equals(e) || "En Tránsito".equals(e) || "En Retorno".equals(e)) {
                asignados++;
            } else {
                mantenimientoBaja++;
            }
        }

        Map<String, Integer> kpis = new HashMap<>();
        kpis.put("totalActivos", todos.size());
        kpis.put("enAlmacen", enAlmacen);
        kpis.put("asignados", asignados);
        kpis.put("mantenimientoBaja", mantenimientoBaja);
        return kpis;
    }

    public String obtenerCategoria(String tipo) {
        if ("Laptop".equals(tipo) || "Tablet".equals(tipo) || "PC Escritorio".equals(tipo)) {
            return "Cómputo";
        } else if ("Proyector".equals(tipo)) {
            return "Proyección";
        } else if ("Parlante".equals(tipo)) {
            return "Multimedia y Audio";
        } else if ("Access Point".equals(tipo)) {
            return "Redes";
        }
        return "";
    }

    public boolean requiereColegio(String estado) {
        return "En Tránsito".equals(estado) || "Asignado".equals(estado) || "En Retorno".equals(estado);
    }

    public List<String> getListaEstados() {
        return Arrays.asList("En Almacén", "En Tránsito", "Asignado", "En Retorno", "En Mantenimiento", "De Baja");
    }

    public List<String> getListaDistritos() {
        return Arrays.asList("Comas", "Carabayllo", "Puente Piedra", "Ancón", "Santa Rosa");
    }

    public List<String> getListaTipos() {
        return Arrays.asList("Laptop", "Tablet", "PC Escritorio", "Proyector", "Parlante", "Access Point");
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}