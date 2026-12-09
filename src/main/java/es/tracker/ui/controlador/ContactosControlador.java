package es.tracker.ui.controlador;

import es.tracker.modelo.Contacto;
import es.tracker.modelo.Empresa;
import es.tracker.ui.Dialogos;
import es.tracker.servicio.ContactoService;
import es.tracker.servicio.EmpresaService;
import es.tracker.ui.Formatos;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.Predicate;

/**
 * Pantalla de gestion de contactos: tabla con buscador a la izquierda y
 * formulario para crear o editar a la derecha. La tabla usa una FilteredList
 * cuyo filtro esta enlazado con el texto del buscador, asi se filtra mientras
 * se escribe sin volver a la base de datos.
 */
public class ContactosControlador implements Initializable {

    private final ContactoService contactoService;
    private final EmpresaService empresaService;
    private final ObservableList<Contacto> contactos = FXCollections.observableArrayList();
    private final FilteredList<Contacto> filtrados = new FilteredList<>(contactos);
    private Contacto contactoEditado;

    @FXML
    private Label lblResumen;
    @FXML
    private TextField txtBuscar;
    @FXML
    private TableView<Contacto> tblContactos;
    @FXML
    private TableColumn<Contacto, String> colNombre;
    @FXML
    private TableColumn<Contacto, String> colEmpresa;
    @FXML
    private TableColumn<Contacto, String> colPuesto;
    @FXML
    private TableColumn<Contacto, String> colEmail;
    @FXML
    private TableColumn<Contacto, String> colTelefono;
    @FXML
    private TableColumn<Contacto, LocalDate> colFecha;
    @FXML
    private Button btnEditar;
    @FXML
    private Button btnBorrar;
    @FXML
    private Label lblTituloFormulario;
    @FXML
    private TextField txtNombre;
    @FXML
    private ComboBox<Empresa> cmbEmpresa;
    @FXML
    private TextField txtPuesto;
    @FXML
    private TextField txtEmail;
    @FXML
    private TextField txtTelefono;
    @FXML
    private DatePicker dpFecha;
    @FXML
    private TextArea txtNotas;
    @FXML
    private Label lblError;
    @FXML
    private Button btnGuardar;

    /**
     * Crea el controlador inyectando los servicios que usa.
     *
     * @param contactoService servicio de contactos
     * @param empresaService  servicio de empresas, para el desplegable
     */
    public ContactosControlador(ContactoService contactoService, EmpresaService empresaService) {
        this.contactoService = contactoService;
        this.empresaService = empresaService;
    }

    /**
     * Se ejecuta al cargar el FXML: prepara la tabla, el buscador y el formulario y carga los contactos.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colNombre.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().getNombre()));
        colEmpresa.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().getEmpresa().getNombre()));
        colPuesto.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().getPuesto()));
        colEmail.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().getEmail()));
        colTelefono.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().getTelefono()));
        colFecha.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getFechaContacto()));
        colFecha.setCellFactory(columna -> Formatos.celdaFecha());

        filtrados.predicateProperty().bind(Bindings.createObjectBinding(
                () -> filtroPorTexto(txtBuscar.getText()), txtBuscar.textProperty()));
        SortedList<Contacto> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tblContactos.comparatorProperty());
        tblContactos.setItems(ordenados);
        tblContactos.setPlaceholder(new Label("No hay contactos que mostrar."));
        lblResumen.textProperty().bind(Bindings.createStringBinding(
                () -> filtrados.size() + " de " + contactos.size() + " contactos", filtrados, contactos));

        BooleanBinding nadaSeleccionado = tblContactos.getSelectionModel().selectedItemProperty().isNull();
        btnEditar.disableProperty().bind(nadaSeleccionado);
        btnBorrar.disableProperty().bind(nadaSeleccionado);

        Formatos.textoSiVacio(cmbEmpresa);
        Formatos.prepararFecha(dpFecha);
        try {
            cmbEmpresa.setItems(FXCollections.observableArrayList(empresaService.listar()));
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar las empresas", e.getMessage());
        }
        btnGuardar.disableProperty().bind(txtNombre.textProperty().isEmpty().or(cmbEmpresa.valueProperty().isNull()));
        for (Control campo : List.of(txtNombre, txtEmail, txtTelefono, dpFecha)) {
            campo.focusedProperty().addListener((observable, antes, ahora) -> campo.getStyleClass().remove("campo-error"));
        }

        limpiarFormulario();
        cargar();
    }

    private static Predicate<Contacto> filtroPorTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return contacto -> true;
        }
        String buscado = texto.strip().toLowerCase(Locale.ROOT);
        return contacto -> (contacto.getNombre() + " " + contacto.getEmpresa().getNombre() + " " + contacto.getPuesto() + " "
                + contacto.getEmail()).toLowerCase(Locale.ROOT).contains(buscado);
    }

    private void cargar() {
        try {
            contactos.setAll(contactoService.listar());
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar los contactos", e.getMessage());
        }
    }

    private void limpiarFormulario() {
        contactoEditado = null;
        lblTituloFormulario.setText("Nuevo contacto");
        txtNombre.clear();
        cmbEmpresa.setValue(null);
        txtPuesto.clear();
        txtEmail.clear();
        txtTelefono.clear();
        dpFecha.setValue(LocalDate.now());
        txtNotas.clear();
        lblError.setText("");
        for (Control campo : List.of(txtNombre, txtEmail, txtTelefono, dpFecha)) {
            campo.getStyleClass().remove("campo-error");
        }
    }

    /**
     * Deja el formulario vacio para crear un contacto nuevo.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onNuevo(ActionEvent actionEvent) {
        tblContactos.getSelectionModel().clearSelection();
        limpiarFormulario();
        txtNombre.requestFocus();
    }

    /**
     * Pasa el contacto elegido al formulario para editarlo.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onEditar(ActionEvent actionEvent) {
        Contacto contacto = tblContactos.getSelectionModel().getSelectedItem();
        limpiarFormulario();
        contactoEditado = contacto;
        lblTituloFormulario.setText("Editar contacto");
        txtNombre.setText(contacto.getNombre());
        cmbEmpresa.setValue(cmbEmpresa.getItems().stream()
                .filter(empresa -> Objects.equals(empresa.getId(), contacto.getEmpresa().getId()))
                .findFirst()
                .orElse(null));
        txtPuesto.setText(contacto.getPuesto());
        txtEmail.setText(contacto.getEmail());
        txtTelefono.setText(contacto.getTelefono());
        dpFecha.setValue(contacto.getFechaContacto());
        txtNotas.setText(contacto.getNotas());
        txtNombre.requestFocus();
    }

    /**
     * Guarda el contacto del formulario; si hay un error lo enseña debajo y marca el campo.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onGuardar(ActionEvent actionEvent) {
        try {
            LocalDate fecha = Formatos.leerFecha(dpFecha);
            Contacto contacto = new Contacto();
            contacto.setId(contactoEditado == null ? null : contactoEditado.getId());
            contacto.setNombre(txtNombre.getText());
            contacto.setEmpresa(cmbEmpresa.getValue());
            contacto.setPuesto(txtPuesto.getText());
            contacto.setEmail(txtEmail.getText());
            contacto.setTelefono(txtTelefono.getText());
            contacto.setFechaContacto(fecha);
            contacto.setNotas(txtNotas.getText());
            if (contactoEditado == null) {
                contactoService.crear(contacto);
            } else {
                contactoService.actualizar(contacto);
            }
            limpiarFormulario();
            cargar();
        } catch (RuntimeException e) {
            String mensaje = e.getMessage() == null ? "Revisa los datos." : e.getMessage();
            marcarCampo(mensaje);
            lblError.setText(mensaje);
        }
    }

    private void marcarCampo(String mensaje) {
        Control campo;
        if (mensaje.startsWith("El email")) {
            campo = txtEmail;
        } else if (mensaje.startsWith("El teléfono")) {
            campo = txtTelefono;
        } else if (mensaje.contains("fecha")) {
            campo = dpFecha;
        } else if (mensaje.contains("nombre")) {
            campo = txtNombre;
        } else {
            return;
        }
        if (!campo.getStyleClass().contains("campo-error")) {
            campo.getStyleClass().add("campo-error");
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
     * Borra el contacto elegido despues de pedir confirmacion.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onBorrar(ActionEvent actionEvent) {
        Contacto contacto = tblContactos.getSelectionModel().getSelectedItem();
        if (!Dialogos.confirmar("Borrar contacto", "¿Seguro que quieres borrar a " + contacto.getNombre() + "?")) {
            return;
        }
        try {
            contactoService.borrar(contacto.getId());
            limpiarFormulario();
            cargar();
        } catch (RuntimeException e) {
            Dialogos.error("No se ha podido borrar el contacto", e.getMessage());
        }
    }
}
