package es.tracker.ui.controlador;

import es.tracker.modelo.Empresa;
import es.tracker.modelo.ResumenEmpresa;
import es.tracker.servicio.EmpresaService;
import es.tracker.ui.Dialogos;
import es.tracker.ui.Formatos;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controlador de la gestion de empresas: tabla con el numero de candidaturas de
 * cada empresa a la izquierda y formulario para crear o editar a la derecha.
 */
public class EmpresasControlador implements Initializable {

    private static final List<String> SECTORES = List.of("Tecnología", "Consultoría", "Telecomunicaciones",
            "Banca", "Seguros", "Administración pública", "Educación", "Sin especificar");

    private final EmpresaService empresaService;
    private final ObservableList<ResumenEmpresa> empresas = FXCollections.observableArrayList();
    private Empresa empresaEditada;

    @FXML
    private Label lblResumen;
    @FXML
    private TableView<ResumenEmpresa> tblEmpresas;
    @FXML
    private TableColumn<ResumenEmpresa, String> colNombre;
    @FXML
    private TableColumn<ResumenEmpresa, String> colSector;
    @FXML
    private TableColumn<ResumenEmpresa, String> colWeb;
    @FXML
    private TableColumn<ResumenEmpresa, Long> colOfertas;
    @FXML
    private Button btnEditar;
    @FXML
    private Button btnBorrar;
    @FXML
    private Label lblTituloFormulario;
    @FXML
    private TextField txtNombre;
    @FXML
    private ComboBox<String> cmbSector;
    @FXML
    private TextField txtWeb;
    @FXML
    private DatePicker dpFechaRegistro;
    @FXML
    private Label lblError;
    @FXML
    private Button btnGuardar;

    /**
     * Crea el controlador inyectando el servicio que usa.
     *
     * @param empresaService servicio de empresas
     */
    public EmpresasControlador(EmpresaService empresaService) {
        this.empresaService = empresaService;
    }

    /**
     * Se ejecuta al cargar el FXML: prepara la tabla y el formulario y carga las empresas.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colNombre.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().empresa().getNombre()));
        colSector.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().empresa().getSector()));
        colWeb.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().empresa().getWeb()));
        colOfertas.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().ofertas()));

        SortedList<ResumenEmpresa> ordenadas = new SortedList<>(empresas);
        ordenadas.comparatorProperty().bind(tblEmpresas.comparatorProperty());
        tblEmpresas.setItems(ordenadas);
        tblEmpresas.setPlaceholder(new Label("Todavía no hay empresas."));

        BooleanBinding nadaSeleccionado = tblEmpresas.getSelectionModel().selectedItemProperty().isNull();
        btnEditar.disableProperty().bind(nadaSeleccionado);
        btnBorrar.disableProperty().bind(nadaSeleccionado);

        cmbSector.setItems(FXCollections.observableArrayList(SECTORES));
        Formatos.prepararFecha(dpFechaRegistro);
        btnGuardar.disableProperty().bind(txtNombre.textProperty().isEmpty()
                .or(cmbSector.getEditor().textProperty().isEmpty()));
        txtNombre.focusedProperty().addListener((observable, antes, ahora) -> txtNombre.getStyleClass().remove("campo-error"));
        txtWeb.focusedProperty().addListener((observable, antes, ahora) -> txtWeb.getStyleClass().remove("campo-error"));

        limpiarFormulario();
        cargar();
    }

    private void cargar() {
        try {
            empresas.setAll(empresaService.listarConNumeroDeOfertas());
            long candidaturas = empresas.stream().mapToLong(ResumenEmpresa::ofertas).sum();
            lblResumen.setText(empresas.size() + " empresas · " + candidaturas + " candidaturas enviadas");
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar las empresas", e.getMessage());
        }
    }

    private void limpiarFormulario() {
        empresaEditada = null;
        lblTituloFormulario.setText("Nueva empresa");
        txtNombre.clear();
        cmbSector.getEditor().clear();
        cmbSector.setValue(null);
        txtWeb.clear();
        dpFechaRegistro.setValue(LocalDate.now());
        lblError.setText("");
        txtNombre.getStyleClass().remove("campo-error");
        txtWeb.getStyleClass().remove("campo-error");
    }

    /**
     * Deja el formulario vacio para crear una empresa nueva.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onNueva(ActionEvent actionEvent) {
        tblEmpresas.getSelectionModel().clearSelection();
        limpiarFormulario();
        txtNombre.requestFocus();
    }

    /**
     * Pasa la empresa elegida al formulario para editarla.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onEditar(ActionEvent actionEvent) {
        Empresa empresa = tblEmpresas.getSelectionModel().getSelectedItem().empresa();
        limpiarFormulario();
        empresaEditada = empresa;
        lblTituloFormulario.setText("Editar empresa");
        txtNombre.setText(empresa.getNombre());
        cmbSector.setValue(empresa.getSector());
        cmbSector.getEditor().setText(empresa.getSector());
        txtWeb.setText(empresa.getWeb());
        dpFechaRegistro.setValue(empresa.getFechaRegistro());
        txtNombre.requestFocus();
    }

    /**
     * Guarda la empresa del formulario; si hay un error lo enseña debajo y marca el campo.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onGuardar(ActionEvent actionEvent) {
        try {
            Empresa empresa = new Empresa();
            empresa.setId(empresaEditada == null ? null : empresaEditada.getId());
            empresa.setNombre(txtNombre.getText());
            empresa.setSector(cmbSector.getEditor().getText());
            empresa.setWeb(txtWeb.getText());
            empresa.setFechaRegistro(Formatos.leerFecha(dpFechaRegistro));
            if (empresaEditada == null) {
                empresaService.crear(empresa);
            } else {
                empresaService.actualizar(empresa);
            }
            limpiarFormulario();
            cargar();
        } catch (RuntimeException e) {
            String mensaje = e.getMessage() == null ? "Revisa los datos." : e.getMessage();
            if (mensaje.contains("empresa llamada") || mensaje.contains("nombre")) {
                txtNombre.getStyleClass().add("campo-error");
            } else if (mensaje.startsWith("La web")) {
                txtWeb.getStyleClass().add("campo-error");
            }
            lblError.setText(mensaje);
        }
    }

    /**
     * Vacia el formulario sin guardar.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onCancelar(ActionEvent actionEvent) {
        limpiarFormulario();
    }

    /**
     * Borra la empresa elegida, con sus contactos y candidaturas, despues de pedir confirmacion.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onBorrar(ActionEvent actionEvent) {
        ResumenEmpresa seleccionada = tblEmpresas.getSelectionModel().getSelectedItem();
        String aviso = " Se borrarán también sus contactos"
                + (seleccionada.ofertas() == 0 ? "." : ", sus " + seleccionada.ofertas()
                + " candidaturas y las entrevistas y notas de esas candidaturas.");
        if (!Dialogos.confirmar("Borrar empresa", "¿Seguro que quieres borrar "
                + seleccionada.empresa().getNombre() + "?" + aviso)) {
            return;
        }
        try {
            empresaService.borrar(seleccionada.empresa().getId());
            limpiarFormulario();
            cargar();
        } catch (RuntimeException e) {
            Dialogos.error("No se ha podido borrar la empresa", e.getMessage());
        }
    }
}
