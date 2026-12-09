package es.tracker.ui.controlador;

import es.tracker.modelo.Empresa;
import es.tracker.modelo.Estado;
import es.tracker.modelo.Oferta;
import es.tracker.servicio.EmpresaService;
import es.tracker.servicio.OfertaService;
import es.tracker.ui.Dialogos;
import es.tracker.ui.Formatos;
import es.tracker.ui.comun.ContextoApp;
import es.tracker.ui.comun.NavegadorEscenas;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.Supplier;

/**
 * Controlador del formulario de alta y edicion de candidaturas. Si en el
 * {@link ContextoApp} hay una candidatura, el formulario se rellena con sus datos
 * y se edita; si no, se da de alta una nueva.
 */
public class OfertaFormularioControlador implements Initializable {

    private final OfertaService ofertaService;
    private final EmpresaService empresaService;
    private Oferta ofertaEditada;

    @FXML
    private Label lblTitulo;
    @FXML
    private TextField txtTitulo;
    @FXML
    private ComboBox<Empresa> cmbEmpresa;
    @FXML
    private ComboBox<Estado> cmbEstado;
    @FXML
    private DatePicker dpFecha;
    @FXML
    private TextField txtEnlace;
    @FXML
    private TextField txtSalario;
    @FXML
    private TextArea txtDescripcion;
    @FXML
    private Label lblError;
    @FXML
    private Button btnGuardar;

    /**
     * Crea el controlador inyectando los servicios que usa.
     *
     * @param ofertaService  servicio de candidaturas
     * @param empresaService servicio de empresas, para el desplegable
     */
    public OfertaFormularioControlador(OfertaService ofertaService, EmpresaService empresaService) {
        this.ofertaService = ofertaService;
        this.empresaService = empresaService;
    }

    /**
     * Se ejecuta al cargar el FXML: prepara los campos y, si hay una candidatura en
     * el contexto, los rellena con sus datos.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cmbEstado.setItems(FXCollections.observableArrayList(Estado.values()));
        Formatos.textoSiVacio(cmbEmpresa);
        Formatos.prepararFecha(dpFecha);
        try {
            cmbEmpresa.setItems(FXCollections.observableArrayList(empresaService.listar()));
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar las empresas", e.getMessage());
        }
        if (cmbEmpresa.getItems().isEmpty()) {
            lblError.setText("Todavía no hay empresas. Créala primero en la pantalla Empresas.");
        }
        btnGuardar.disableProperty().bind(txtTitulo.textProperty().isEmpty()
                .or(cmbEmpresa.valueProperty().isNull())
                .or(cmbEstado.valueProperty().isNull()));
        for (Control campo : List.of(txtTitulo, cmbEmpresa, dpFecha, txtSalario, txtEnlace)) {
            campo.focusedProperty().addListener((observable, antes, ahora) -> campo.getStyleClass().remove("campo-error"));
        }

        if (ContextoApp.getInstance().getDatos().containsKey(ContextoApp.OFERTA)) {
            ofertaEditada = (Oferta) ContextoApp.getInstance().get(ContextoApp.OFERTA);
            lblTitulo.setText("Editar candidatura");
            txtTitulo.setText(ofertaEditada.getTitulo());
            cmbEmpresa.setValue(cmbEmpresa.getItems().stream()
                    .filter(empresa -> Objects.equals(empresa.getId(), ofertaEditada.getEmpresa().getId()))
                    .findFirst()
                    .orElse(null));
            cmbEstado.setValue(ofertaEditada.getEstado());
            dpFecha.setValue(ofertaEditada.getFechaPostulacion());
            txtEnlace.setText(ofertaEditada.getEnlace());
            txtSalario.setText(ofertaEditada.getSalario() == null ? ""
                    : Formatos.salario(ofertaEditada.getSalario()).replace(" €", ""));
            txtDescripcion.setText(ofertaEditada.getDescripcion());
        } else {
            lblTitulo.setText("Nueva candidatura");
            cmbEstado.setValue(Estado.PENDIENTE);
            dpFecha.setValue(LocalDate.now());
        }
    }

    /**
     * Valida el formulario y guarda la candidatura; si todo va bien abre su detalle.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onGuardar(ActionEvent actionEvent) {
        List<String> errores = new ArrayList<>();
        LocalDate fecha = leer(dpFecha, errores, () -> Formatos.leerFecha(dpFecha));
        Double salario = leer(txtSalario, errores, () -> Formatos.leerSalario(txtSalario.getText()));
        if (fecha == null && !dpFecha.getStyleClass().contains("campo-error")) {
            marcar(dpFecha);
            errores.add("La fecha de postulación es obligatoria.");
        }
        if (txtTitulo.getText().isBlank()) {
            marcar(txtTitulo);
            errores.add("El título no puede estar vacío.");
        }
        if (!errores.isEmpty()) {
            lblError.setText(String.join("\n", errores));
            return;
        }

        Oferta oferta = new Oferta();
        oferta.setId(ofertaEditada == null ? null : ofertaEditada.getId());
        oferta.setTitulo(txtTitulo.getText());
        oferta.setEmpresa(cmbEmpresa.getValue());
        oferta.setEstado(cmbEstado.getValue());
        oferta.setFechaPostulacion(fecha);
        oferta.setEnlace(txtEnlace.getText());
        oferta.setDescripcion(txtDescripcion.getText());
        oferta.setSalario(salario);
        try {
            if (ofertaEditada == null) {
                oferta = ofertaService.crear(oferta);
            } else {
                ofertaService.actualizar(oferta);
            }
            ContextoApp.getInstance().put(ContextoApp.OFERTA, oferta);
            NavegadorEscenas.navegarA("oferta-detalle.fxml", oferta.getTitulo());
        } catch (RuntimeException e) {
            lblError.setText(e.getMessage());
        }
    }

    /**
     * Vuelve sin guardar: al detalle si se estaba editando o al listado si era nueva.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onCancelar(ActionEvent actionEvent) {
        if (ofertaEditada == null) {
            NavegadorEscenas.navegarA("ofertas.fxml", "Candidaturas");
        } else {
            NavegadorEscenas.navegarA("oferta-detalle.fxml", ofertaEditada.getTitulo());
        }
    }

    private <T> T leer(Control campo, List<String> errores, Supplier<T> lectura) {
        try {
            return lectura.get();
        } catch (IllegalArgumentException e) {
            marcar(campo);
            errores.add(e.getMessage());
            return null;
        }
    }

    private static void marcar(Control campo) {
        if (!campo.getStyleClass().contains("campo-error")) {
            campo.getStyleClass().add("campo-error");
        }
    }
}
