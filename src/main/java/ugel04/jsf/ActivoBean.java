package ugel04.jsf;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import ugel04.modelo.ActivoDTO;
import ugel04.modelo.InstitucionDTO;
import ugel04.servicio.ActivoServicio;

@Named("activoBean")
@ViewScoped
public class ActivoBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ActivoServicio servicio = new ActivoServicio();

    private List<ActivoDTO> activos = new ArrayList<>();
    private List<InstitucionDTO> instituciones = new ArrayList<>();

    // kpis
    private int totalActivos;
    private int enAlmacen;
    private int asignados;
    private int mantenimientoBaja;

    // filtros
    private String filtroTexto = "";
    private String filtroEstado = "";
    private String filtroDistrito = "";

    // form de registro y edicion
    private Integer idEdicion;
    private ActivoDTO activoForm = new ActivoDTO();
    private boolean modoEdicion = false;

    // baja logica
    private ActivoDTO activoBaja;
    private String motivoBaja = "";

    @PostConstruct
    public void init() {
        cargarDatos();
    }

    public void cargarDatos() {
        try {
            List<ActivoDTO> todos = servicio.listarTodos();
            Map<String, Integer> kpis = servicio.calcularKpis(todos);
            totalActivos = kpis.get("totalActivos");
            enAlmacen = kpis.get("enAlmacen");
            asignados = kpis.get("asignados");
            mantenimientoBaja = kpis.get("mantenimientoBaja");

            instituciones = servicio.listarInstituciones();
            activos = servicio.buscar(filtroTexto, filtroEstado, filtroDistrito);
        } catch (SQLException e) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Error de base de datos: " + e.getMessage());
        }
    }

    public void filtrar() {
        try {
            activos = servicio.buscar(filtroTexto, filtroEstado, filtroDistrito);
        } catch (SQLException e) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Error al filtrar: " + e.getMessage());
        }
    }

    public void limpiarFiltros() {
        filtroTexto = "";
        filtroEstado = "";
        filtroDistrito = "";
        cargarDatos();
    }

    // navegacion hacia el form creacion
    public String irANuevo() {
        return "activo-form?faces-redirect=true";
    }

    // navegacion hacia form edicion
    public String irAEditar(int idActivo) {
        return "activo-form?faces-redirect=true&id=" + idActivo;
    }

    // se ejecuta en prerenderview 
    public void inicializarFormulario() {
        if (FacesContext.getCurrentInstance().isPostback()) {
            return;
        }
        try {
            instituciones = servicio.listarInstituciones();
            if (idEdicion != null && idEdicion > 0) {
                ActivoDTO encontrado = servicio.buscarPorId(idEdicion);
                if (encontrado != null) {
                    activoForm = encontrado;
                    modoEdicion = true;
                    return;
                }
            }
            activoForm = new ActivoDTO();
            activoForm.setEstado("En Almacén");
            modoEdicion = false;
        } catch (SQLException e) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "No se pudo cargar el formulario: " + e.getMessage());
        }
    }

    public void onCambioTipo() {
        activoForm.setCategoria(servicio.obtenerCategoria(activoForm.getTipoEquipo()));
    }

    public void onCambioEstado() {
        if (!servicio.requiereColegio(activoForm.getEstado())) {
            activoForm.setIdIeAsignada(null);
        }
    }

    public String guardar() {
        try {
            if (modoEdicion) {
                servicio.actualizar(activoForm);
                agregarMensajeFlash(FacesMessage.SEVERITY_INFO,
                        "Activo " + activoForm.getCodigoPatrimonial() + " actualizado correctamente (JSF).");
            } else {
                servicio.registrar(activoForm);
                agregarMensajeFlash(FacesMessage.SEVERITY_INFO,
                        "Activo " + activoForm.getCodigoPatrimonial() + " registrado correctamente (JSF).");
            }
            return "gestion-jsf?faces-redirect=true";

        } catch (IllegalArgumentException e) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, e.getMessage());
        } catch (SQLIntegrityConstraintViolationException e) {
            String detalle = String.valueOf(e.getMessage());
            if (detalle.contains("codigo_patrimonial")) {
                agregarMensaje(FacesMessage.SEVERITY_ERROR, "Ya existe un activo con ese código patrimonial.");
            } else if (detalle.contains("numero_serie")) {
                agregarMensaje(FacesMessage.SEVERITY_ERROR, "Ya existe un activo con ese número de serie.");
            } else {
                agregarMensaje(FacesMessage.SEVERITY_ERROR, "Error de duplicidad: " + detalle);
            }
        } catch (SQLException e) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Error en la base de datos: " + e.getMessage());
        }
        return null;
    }

    public void prepararBaja(ActivoDTO activo) {
        this.activoBaja = activo;
        this.motivoBaja = "";
    }

    public void cancelarBaja() {
        this.activoBaja = null;
        this.motivoBaja = "";
    }

    public void confirmarBaja() {
        if (activoBaja == null) {
            return;
        }
        try {
            servicio.darDeBaja(activoBaja.getIdActivo(), motivoBaja);
            agregarMensaje(FacesMessage.SEVERITY_INFO,
                    "El activo " + activoBaja.getCodigoPatrimonial() + " fue dado de baja correctamente.");
            activoBaja = null;
            motivoBaja = "";
            cargarDatos();
        } catch (IllegalArgumentException e) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, e.getMessage());
        } catch (SQLException e) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Error en la base de datos: " + e.getMessage());
        }
    }

    // helpers visuales para las vistas
    public boolean isRequiereColegioActual() {
        return servicio.requiereColegio(activoForm.getEstado());
    }

    public String getAyudaColegio() {
        String est = activoForm.getEstado() == null ? "En Almacén" : activoForm.getEstado();
        if (servicio.requiereColegio(est)) {
            return "Obligatorio: el estado \"" + est + "\" requiere seleccionar una I.E.";
        }
        return "Con el estado \"" + est + "\" el equipo permanece en el Almacén Central.";
    }

    public String claseEstado(String estado) {
        if ("Asignado".equals(estado)) return "est-asignado";
        if ("En Almacén".equals(estado)) return "est-almacen";
        if ("En Tránsito".equals(estado)) return "est-transito";
        if ("En Retorno".equals(estado)) return "est-retorno";
        if ("En Mantenimiento".equals(estado)) return "est-mantenimiento";
        return "est-baja";
    }

    public String iconoEstado(String estado) {
        if ("Asignado".equals(estado)) return "bi-check-circle-fill";
        if ("En Almacén".equals(estado)) return "bi-box-seam";
        if ("En Tránsito".equals(estado)) return "bi-truck";
        if ("En Retorno".equals(estado)) return "bi-arrow-return-left";
        if ("En Mantenimiento".equals(estado)) return "bi-wrench";
        return "bi-x-octagon-fill";
    }

    public String iconoEquipo(String tipo) {
        if ("Laptop".equals(tipo)) return "bi-laptop";
        if ("Proyector".equals(tipo)) return "bi-projector";
        if ("Tablet".equals(tipo)) return "bi-tablet";
        if ("Parlante".equals(tipo)) return "bi-speaker";
        if ("PC Escritorio".equals(tipo)) return "bi-pc-display";
        if ("Access Point".equals(tipo)) return "bi-router";
        return "bi-hdd";
    }

    public String colorIconoEquipo(String tipo) {
        if ("Laptop".equals(tipo)) return "ico-laptop";
        if ("Proyector".equals(tipo)) return "ico-proyector";
        if ("Tablet".equals(tipo)) return "ico-tablet";
        if ("Parlante".equals(tipo)) return "ico-parlante";
        if ("PC Escritorio".equals(tipo)) return "ico-pc";
        if ("Access Point".equals(tipo)) return "ico-ap";
        return "ico-laptop";
    }

    public List<String> getListaEstados() { return servicio.getListaEstados(); }
    public List<String> getListaDistritos() { return servicio.getListaDistritos(); }
    public List<String> getListaTipos() { return servicio.getListaTipos(); }

    private void agregarMensaje(FacesMessage.Severity severidad, String texto) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severidad, texto, null));
    }

    private void agregarMensajeFlash(FacesMessage.Severity severidad, String texto) {
        FacesContext ctx = FacesContext.getCurrentInstance();
        ctx.getExternalContext().getFlash().setKeepMessages(true);
        ctx.addMessage(null, new FacesMessage(severidad, texto, null));
    }

    // geters y seters
    public List<ActivoDTO> getActivos() { return activos; }
    public List<InstitucionDTO> getInstituciones() { return instituciones; }
    public int getTotalActivos() { return totalActivos; }
    public int getEnAlmacen() { return enAlmacen; }
    public int getAsignados() { return asignados; }
    public int getMantenimientoBaja() { return mantenimientoBaja; }
    public String getFiltroTexto() { return filtroTexto; }
    public void setFiltroTexto(String filtroTexto) { this.filtroTexto = filtroTexto; }
    public String getFiltroEstado() { return filtroEstado; }
    public void setFiltroEstado(String filtroEstado) { this.filtroEstado = filtroEstado; }
    public String getFiltroDistrito() { return filtroDistrito; }
    public void setFiltroDistrito(String filtroDistrito) { this.filtroDistrito = filtroDistrito; }
    public Integer getIdEdicion() { return idEdicion; }
    public void setIdEdicion(Integer idEdicion) { this.idEdicion = idEdicion; }
    public ActivoDTO getActivoForm() { return activoForm; }
    public void setActivoForm(ActivoDTO activoForm) { this.activoForm = activoForm; }
    public boolean isModoEdicion() { return modoEdicion; }
    public ActivoDTO getActivoBaja() { return activoBaja; }
    public String getMotivoBaja() { return motivoBaja; }
    public void setMotivoBaja(String motivoBaja) { this.motivoBaja = motivoBaja; }
}