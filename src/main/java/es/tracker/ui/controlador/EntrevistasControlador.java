package es.tracker.ui.controlador;

import es.tracker.modelo.Entrevista;
import es.tracker.modelo.FiltroOferta;
import es.tracker.modelo.Oferta;
import es.tracker.modelo.ResultadoEntrevista;
import es.tracker.modelo.TipoEntrevista;
import es.tracker.servicio.EntrevistaService;
import es.tracker.servicio.OfertaService;
import es.tracker.ui.Dialogos;
import es.tracker.ui.Formatos;
import es.tracker.ui.comun.ContextoApp;
import es.tracker.ui.comun.NavegadorEscenas;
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
import javafx.scene.control.TextArea;

import java.net.URL;
import java.time.LocalDate;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * Controlador de la gestion de entrevistas: tabla con todas las entrevistas a la
 * izquierda y formulario para crear o editar a la derecha.
 */
public class EntrevistasControlador implements Initializable {

    private final EntrevistaService entrevistaService;
    private final OfertaService ofertaService;
    private final ObservableList<Entrevista> entrevistas = FXCollections.observableArrayList();
    private Entrevista entrevistaEditada;

    @FXML
    private Label lblResumen;
    @FXML
    private TableView<Entrevista> tblEntrevistas;
    @FXML
    private TableColumn<Entrevista, LocalDate> colFecha;
    @FXML
    private TableColumn<Entrevista, String> colCandidatura;
    @FXML
    private TableColumn<Entrevista, String> colEmpresa;
    @FXML
    private TableColumn<Entrevista, TipoEntrevista> colTipo;
    @FXML
    private TableColumn<Entrevista, ResultadoEntrevista> colResultado;
    @FXML
    private Button btnVerCandidatura;
    @FXML
    private Button btnEditar;
    @FXML
    private Button btnBorrar;
    @FXML
    private Label lblTituloFormulario;
    @FXML
    private ComboBox<Oferta> cmbOferta;
    @FXML
    private DatePicker dpFecha;
    @FXML
    private ComboBox<TipoEntrevista> cmbTipo;
    @FXML
    private ComboBox<ResultadoEntrevista> cmbResultado;
    @FXML
    private TextArea txtNotas;
    @FXML
    private Label lblError;
    @FXML
    private Button btnGuardar;

    /**
     * Crea el controlador inyectando los servicios que usa.
     *
     * @param entrevistaService servicio de entrevistas
     * @param ofertaService     servicio de candidaturas, para el desplegable
     */
    public EntrevistasControlador(EntrevistaService entrevistaService, OfertaService ofertaService) {
        this.entrevistaService = entrevistaService;
        this.ofertaService = ofertaService;
    }

    /**
     * Se ejecuta al cargar el FXML: prepara la tabla y el formulario y carga las entrevistas.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colFecha.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getFecha()));
        colFecha.setCellFactory(columna -> Formatos.celdaFecha());
        colCandidatura.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().getOferta().getTitulo()));
        colEmpresa.setCellValueFactory(celda -> new ReadOnlyStringWrapper(
                celda.getValue().getOferta().getEmpresa().getNombre()));
        colTipo.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getTipo()));
        colResultado.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getResultado()));
        colResultado.setCellFactory(columna -> new CeldaResultado<>());

        SortedList<Entrevista> ordenadas = new SortedList<>(entrevistas);
        ordenadas.comparatorProperty().bind(tblEntrevistas.comparatorProperty());
        tblEntrevistas.setItems(ordenadas);
        tblEntrevistas.setPlaceholder(new Label("Todavía no hay entrevistas."));

        BooleanBinding nadaSeleccionado = tblEntrevistas.getSelectionModel().selectedItemProperty().isNull();
        btnVerCandidatura.disableProperty().bind(nadaSeleccionado);
        btnEditar.disableProperty().bind(nadaSeleccionado);
        btnBorrar.disableProperty().bind(nadaSeleccionado);

        cmbTipo.setItems(FXCollections.observableArrayList(TipoEntrevista.values()));
        cmbResultado.setItems(FXCollections.observableArrayList(ResultadoEntrevista.values()));
        Formatos.textoSiVacio(cmbOferta);
        Formatos.textoSiVacio(cmbTipo);
        Formatos.prepararFecha(dpFecha);
        btnGuardar.disableProperty().bind(cmbOferta.valueProperty().isNull()
                .or(cmbTipo.valueProperty().isNull())
                .or(cmbResultado.valueProperty().isNull()));

        try {
            cmbOferta.setItems(FXCollections.observableArrayList(ofertaService.buscar(FiltroOferta.TODAS)));
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar las candidaturas", e.getMessage());
        }
        limpiarFormulario();
        cargar();
    }

    private void cargar() {
        try {
            entrevistas.setAll(entrevistaService.listar());
            long pendientes = entrevistas.stream()
                    .filter(entrevista -> entrevista.getResultado() == ResultadoEntrevista.PENDIENTE)
                    .count();
            lblResumen.setText(entrevistas.size() + (entrevistas.size() == 1 ? " entrevista · " : " entrevistas · ")
                    + pendientes + (pendientes == 1 ? " pendiente de resultado" : " pendientes de resultado"));
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar las entrevistas", e.getMessage());
        }
    }

    private void limpiarFormulario() {
        entrevistaEditada = null;
        lblTituloFormulario.setText("Nueva entrevista");
        cmbOferta.setValue(null);
        dpFecha.setValue(LocalDate.now());
        cmbTipo.setValue(null);
        cmbResultado.setValue(ResultadoEntrevista.PENDIENTE);
        txtNotas.clear();
        lblError.setText("");
    }

    /**
     * Deja el formulario vacio para crear una entrevista nueva.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onNueva(ActionEvent actionEvent) {
        tblEntrevistas.getSelectionModel().clearSelection();
        limpiarFormulario();
        cmbOferta.requestFocus();
    }

    /**
     * Pasa la entrevista elegida al formulario para editarla.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onEditar(ActionEvent actionEvent) {
        Entrevista entrevista = tblEntrevistas.getSelectionModel().getSelectedItem();
        limpiarFormulario();
        entrevistaEditada = entrevista;
        lblTituloFormulario.setText("Editar entrevista");
        cmbOferta.setValue(cmbOferta.getItems().stream()
                .filter(oferta -> Objects.equals(oferta.getId(), entrevista.getOferta().getId()))
                .findFirst()
                .orElse(entrevista.getOferta()));
        dpFecha.setValue(entrevista.getFecha());
        cmbTipo.setValue(entrevista.getTipo());
        cmbResultado.setValue(entrevista.getResultado());
        txtNotas.setText(entrevista.getNotas());
    }

    /**
     * Guarda la entrevista del formulario; si hay un error lo enseña debajo.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onGuardar(ActionEvent actionEvent) {
        try {
            Entrevista entrevista = new Entrevista();
            entrevista.setId(entrevistaEditada == null ? null : entrevistaEditada.getId());
            entrevista.setOferta(cmbOferta.getValue());
            entrevista.setFecha(Formatos.leerFecha(dpFecha));
            entrevista.setTipo(cmbTipo.getValue());
            entrevista.setResultado(cmbResultado.getValue());
            entrevista.setNotas(txtNotas.getText());
            if (entrevistaEditada == null) {
                entrevistaService.crear(entrevista);
            } else {
                entrevistaService.actualizar(entrevista);
            }
            limpiarFormulario();
            cargar();
        } catch (RuntimeException e) {
            lblError.setText(e.getMessage());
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
     * Abre el detalle de la candidatura de la entrevista elegida.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onVerCandidatura(ActionEvent actionEvent) {
        Oferta oferta = tblEntrevistas.getSelectionModel().getSelectedItem().getOferta();
        ContextoApp.getInstance().put(ContextoApp.OFERTA, oferta);
        NavegadorEscenas.navegarA("oferta-detalle.fxml", oferta.getTitulo());
    }

    /**
     * Borra la entrevista elegida despues de pedir confirmacion.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onBorrar(ActionEvent actionEvent) {
        Entrevista entrevista = tblEntrevistas.getSelectionModel().getSelectedItem();
        if (!Dialogos.confirmar("Borrar entrevista", "¿Seguro que quieres borrar la entrevista del "
                + Formatos.fecha(entrevista.getFecha()) + " de «" + entrevista.getOferta().getTitulo() + "»?")) {
            return;
        }
        try {
            entrevistaService.borrar(entrevista.getId());
            limpiarFormulario();
            cargar();
        } catch (RuntimeException e) {
            Dialogos.error("No se ha podido borrar la entrevista", e.getMessage());
        }
    }
}
