package es.tracker.ui.controlador;

import es.tracker.modelo.Contacto;
import es.tracker.modelo.Empresa;
import es.tracker.modelo.Entrevista;
import es.tracker.modelo.Nota;
import es.tracker.modelo.Oferta;
import es.tracker.modelo.ResultadoEntrevista;
import es.tracker.modelo.TipoEntrevista;
import es.tracker.servicio.ContactoService;
import es.tracker.servicio.EntrevistaService;
import es.tracker.servicio.NotaService;
import es.tracker.servicio.OfertaService;
import es.tracker.ui.Dialogos;
import es.tracker.ui.Formatos;
import es.tracker.ui.comun.ContextoApp;
import es.tracker.ui.comun.NavegadorEscenas;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

/**
 * Controlador del detalle de una candidatura: sus datos, la empresa con sus contactos,
 * sus notas y sus entrevistas en paneles desplegables, y el boton del asistente de IA.
 * La candidatura llega por el {@link ContextoApp}. Las listas son ObservableList y los
 * textos de los paneles y los botones estan enlazados con bindings.
 */
public class OfertaDetalleControlador implements Initializable {

    private final OfertaService ofertaService;
    private final EntrevistaService entrevistaService;
    private final NotaService notaService;
    private final ContactoService contactoService;
    private final ObservableList<Entrevista> entrevistas = FXCollections.observableArrayList();
    private final ObservableList<Nota> notas = FXCollections.observableArrayList();
    private final ObservableList<Contacto> contactos = FXCollections.observableArrayList();
    private final ObjectProperty<Nota> notaEditada = new SimpleObjectProperty<>();
    private Oferta oferta;

    @FXML
    private Label lblTitulo;
    @FXML
    private Label lblSubtitulo;
    @FXML
    private Label lblEstado;
    @FXML
    private Label lblPuesto;
    @FXML
    private Label lblEstadoTexto;
    @FXML
    private Label lblFecha;
    @FXML
    private Hyperlink lnkEnlace;
    @FXML
    private Label lblSalario;
    @FXML
    private Label lblDescripcion;
    @FXML
    private Label lblEmpresa;
    @FXML
    private Label lblSector;
    @FXML
    private Hyperlink lnkWeb;
    @FXML
    private Label lblRegistrada;
    @FXML
    private ListView<Contacto> lstContactos;
    @FXML
    private TitledPane panelNotas;
    @FXML
    private TableView<Nota> tblNotas;
    @FXML
    private TableColumn<Nota, LocalDate> colNotaFecha;
    @FXML
    private TableColumn<Nota, String> colNotaContenido;
    @FXML
    private TextArea txtNota;
    @FXML
    private Button btnGuardarNota;
    @FXML
    private Button btnCancelarNota;
    @FXML
    private Button btnEditarNota;
    @FXML
    private Button btnBorrarNota;
    @FXML
    private TitledPane panelEntrevistas;
    @FXML
    private TableView<Entrevista> tblEntrevistas;
    @FXML
    private TableColumn<Entrevista, LocalDate> colEntFecha;
    @FXML
    private TableColumn<Entrevista, TipoEntrevista> colEntTipo;
    @FXML
    private TableColumn<Entrevista, ResultadoEntrevista> colEntResultado;
    @FXML
    private Button btnEditarEntrevista;
    @FXML
    private Button btnBorrarEntrevista;

    /**
     * Crea el controlador inyectando los servicios que usa.
     *
     * @param ofertaService     servicio de candidaturas
     * @param entrevistaService servicio de entrevistas
     * @param notaService       servicio de notas
     * @param contactoService   servicio de contactos
     */
    public OfertaDetalleControlador(OfertaService ofertaService, EntrevistaService entrevistaService,
                                    NotaService notaService, ContactoService contactoService) {
        this.ofertaService = ofertaService;
        this.entrevistaService = entrevistaService;
        this.notaService = notaService;
        this.contactoService = contactoService;
    }

    /**
     * Se ejecuta al cargar el FXML: prepara las tablas y carga la candidatura del contexto.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        prepararEntrevistas();
        prepararNotas();
        prepararContactos();
        if (ContextoApp.getInstance().getDatos().containsKey(ContextoApp.OFERTA)) {
            Oferta elegida = (Oferta) ContextoApp.getInstance().get(ContextoApp.OFERTA);
            mostrar(elegida.getId());
        }
    }

    private void prepararEntrevistas() {
        colEntFecha.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getFecha()));
        colEntFecha.setCellFactory(columna -> Formatos.celdaFecha());
        colEntTipo.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getTipo()));
        colEntResultado.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getResultado()));
        colEntResultado.setCellFactory(columna -> new CeldaResultado<>());
        tblEntrevistas.setItems(entrevistas);
        tblEntrevistas.setPlaceholder(new Label("Todavía no hay entrevistas."));
        panelEntrevistas.textProperty().bind(Bindings.size(entrevistas).asString("Entrevistas (%d)"));

        BooleanBinding nadaSeleccionado = tblEntrevistas.getSelectionModel().selectedItemProperty().isNull();
        btnEditarEntrevista.disableProperty().bind(nadaSeleccionado);
        btnBorrarEntrevista.disableProperty().bind(nadaSeleccionado);
    }

    private void prepararNotas() {
        colNotaFecha.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getFecha()));
        colNotaFecha.setCellFactory(columna -> Formatos.celdaFecha());
        colNotaContenido.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().getContenido()));
        colNotaContenido.setCellFactory(columna -> new TableCell<>() {
            private final Label texto = new Label();

            {
                texto.setWrapText(true);
                texto.maxWidthProperty().bind(columna.widthProperty().subtract(16));
            }

            @Override
            protected void updateItem(String contenido, boolean vacia) {
                super.updateItem(contenido, vacia);
                texto.setText(contenido);
                setGraphic(vacia ? null : texto);
            }
        });
        tblNotas.setItems(notas);
        tblNotas.setPlaceholder(new Label("Todavía no hay notas."));
        panelNotas.textProperty().bind(Bindings.size(notas).asString("Notas (%d)"));

        BooleanBinding nadaSeleccionado = tblNotas.getSelectionModel().selectedItemProperty().isNull();
        btnEditarNota.disableProperty().bind(nadaSeleccionado);
        btnBorrarNota.disableProperty().bind(nadaSeleccionado);
        btnGuardarNota.disableProperty().bind(Bindings.createBooleanBinding(
                () -> txtNota.getText() == null || txtNota.getText().isBlank(), txtNota.textProperty()));
        btnGuardarNota.textProperty().bind(Bindings.when(notaEditada.isNull())
                .then("+ Añadir nota")
                .otherwise("Guardar cambios"));
        btnCancelarNota.visibleProperty().bind(notaEditada.isNotNull());
        btnCancelarNota.managedProperty().bind(btnCancelarNota.visibleProperty());
    }

    private void prepararContactos() {
        lstContactos.setItems(contactos);
        lstContactos.setPlaceholder(new Label("No hay contactos en esta empresa."));
        lstContactos.setCellFactory(lista -> new ListCell<>() {
            @Override
            protected void updateItem(Contacto contacto, boolean vacia) {
                super.updateItem(contacto, vacia);
                if (vacia || contacto == null) {
                    setText(null);
                    return;
                }
                String puesto = contacto.getPuesto().isEmpty() ? "" : " · " + contacto.getPuesto();
                String email = contacto.getEmail().isEmpty() ? "" : "\n" + contacto.getEmail();
                setText(contacto.getNombre() + puesto + email);
            }
        });
    }

    private void mostrar(int idOferta) {
        try {
            oferta = ofertaService.ver(idOferta);
        } catch (RuntimeException e) {
            Dialogos.error("No se puede mostrar la candidatura", e.getMessage());
            NavegadorEscenas.navegarA("ofertas.fxml", "Candidaturas");
            return;
        }
        ContextoApp.getInstance().put(ContextoApp.OFERTA, oferta);
        Empresa empresa = oferta.getEmpresa();
        lblTitulo.setText(oferta.getTitulo());
        lblSubtitulo.setText(empresa.getNombre() + " · enviada el " + Formatos.fecha(oferta.getFechaPostulacion()));
        lblEstado.setText(oferta.getEstado().toString());
        lblEstado.getStyleClass().add("estado-" + oferta.getEstado().texto());
        lblPuesto.setText(oferta.getTitulo());
        lblEstadoTexto.setText(oferta.getEstado().toString());
        lblFecha.setText(Formatos.fecha(oferta.getFechaPostulacion()));
        mostrarEnlace(lnkEnlace, oferta.getEnlace());
        lblSalario.setText(oferta.getSalario() == null ? "No indicado" : Formatos.salario(oferta.getSalario()) + " / año");
        lblDescripcion.setText(oferta.getDescripcion().isEmpty() ? "Sin descripción." : oferta.getDescripcion());
        lblEmpresa.setText(empresa.getNombre());
        lblSector.setText(empresa.getSector());
        mostrarEnlace(lnkWeb, empresa.getWeb());
        lblRegistrada.setText(Formatos.fecha(empresa.getFechaRegistro()));
        cargarEntrevistas();
        cargarNotas();
        cargarContactos();
    }

    private void cargarEntrevistas() {
        try {
            entrevistas.setAll(entrevistaService.deOferta(oferta.getId()));
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar las entrevistas", e.getMessage());
        }
    }

    private void cargarNotas() {
        try {
            notas.setAll(notaService.deOferta(oferta.getId()));
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar las notas", e.getMessage());
        }
    }

    private void cargarContactos() {
        try {
            contactos.setAll(contactoService.deEmpresa(oferta.getEmpresa().getId()));
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar los contactos", e.getMessage());
        }
    }

    private static void mostrarEnlace(Hyperlink enlace, String url) {
        enlace.setText(url.isEmpty() ? "—" : url);
        enlace.setDisable(url.isEmpty());
    }

    /**
     * Vuelve al listado de candidaturas.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onVolver(ActionEvent actionEvent) {
        NavegadorEscenas.navegarA("ofertas.fxml", "Candidaturas");
    }

    /**
     * Abre el formulario para editar la candidatura (sigue en el contexto).
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onEditar(ActionEvent actionEvent) {
        NavegadorEscenas.navegarA("oferta-formulario.fxml", "Editar candidatura");
    }

    /**
     * Borra la candidatura con sus entrevistas y notas despues de pedir confirmacion.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onBorrar(ActionEvent actionEvent) {
        if (!Dialogos.confirmar("Borrar candidatura", "¿Seguro que quieres borrar «" + oferta.getTitulo()
                + "»? También se borrarán sus " + entrevistas.size() + " entrevistas y sus "
                + notas.size() + " notas.")) {
            return;
        }
        try {
            ofertaService.borrar(oferta.getId());
            ContextoApp.getInstance().getDatos().remove(ContextoApp.OFERTA);
            NavegadorEscenas.navegarA("ofertas.fxml", "Candidaturas");
        } catch (RuntimeException e) {
            Dialogos.error("No se ha podido borrar la candidatura", e.getMessage());
        }
    }

    /**
     * Abre el asistente de IA para generar una carta de presentacion de esta candidatura.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onAsistenteIa(ActionEvent actionEvent) {
        NavegadorEscenas.abrirDialogo("asistente-ia.fxml", "Asistente IA · carta de presentación");
    }

    /**
     * Abre el enlace de la oferta en el navegador web.
     *
     * @param actionEvent evento del enlace
     */
    @FXML
    public void onAbrirEnlace(ActionEvent actionEvent) {
        NavegadorEscenas.abrirEnlace(oferta.getEnlace());
    }

    /**
     * Abre la web de la empresa en el navegador web.
     *
     * @param actionEvent evento del enlace
     */
    @FXML
    public void onAbrirWeb(ActionEvent actionEvent) {
        NavegadorEscenas.abrirEnlace(oferta.getEmpresa().getWeb());
    }

    /**
     * Guarda la nota escrita: la crea si es nueva o guarda los cambios si se estaba editando.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onGuardarNota(ActionEvent actionEvent) {
        Nota editada = notaEditada.get();
        Nota nota = new Nota();
        nota.setOferta(oferta);
        nota.setContenido(txtNota.getText());
        try {
            if (editada == null) {
                nota.setFecha(LocalDate.now());
                notaService.crear(nota);
            } else {
                nota.setId(editada.getId());
                nota.setFecha(editada.getFecha());
                notaService.actualizar(nota);
            }
            limpiarNota();
            cargarNotas();
        } catch (RuntimeException e) {
            Dialogos.error("No se ha podido guardar la nota", e.getMessage());
        }
    }

    /**
     * Pasa la nota elegida al cuadro de texto para editarla.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onEditarNota(ActionEvent actionEvent) {
        Nota nota = tblNotas.getSelectionModel().getSelectedItem();
        notaEditada.set(nota);
        txtNota.setText(nota.getContenido());
        txtNota.requestFocus();
    }

    /**
     * Deja de editar la nota y limpia el cuadro de texto.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onCancelarNota(ActionEvent actionEvent) {
        limpiarNota();
    }

    /**
     * Borra la nota elegida despues de pedir confirmacion.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onBorrarNota(ActionEvent actionEvent) {
        Nota nota = tblNotas.getSelectionModel().getSelectedItem();
        if (!Dialogos.confirmar("Borrar nota", "¿Seguro que quieres borrar la nota del "
                + Formatos.fecha(nota.getFecha()) + "?")) {
            return;
        }
        try {
            notaService.borrar(nota.getId());
            limpiarNota();
            cargarNotas();
        } catch (RuntimeException e) {
            Dialogos.error("No se ha podido borrar la nota", e.getMessage());
        }
    }

    private void limpiarNota() {
        notaEditada.set(null);
        txtNota.clear();
    }

    /**
     * Abre el dialogo para añadir una entrevista a la candidatura.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onAnadirEntrevista(ActionEvent actionEvent) {
        ContextoApp.getInstance().getDatos().remove(ContextoApp.ENTREVISTA);
        abrirDialogoEntrevista("Nueva entrevista");
    }

    /**
     * Abre el dialogo para editar la entrevista elegida.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onEditarEntrevista(ActionEvent actionEvent) {
        ContextoApp.getInstance().put(ContextoApp.ENTREVISTA, tblEntrevistas.getSelectionModel().getSelectedItem());
        abrirDialogoEntrevista("Editar entrevista");
    }

    /**
     * Borra la entrevista elegida despues de pedir confirmacion.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onBorrarEntrevista(ActionEvent actionEvent) {
        Entrevista entrevista = tblEntrevistas.getSelectionModel().getSelectedItem();
        if (!Dialogos.confirmar("Borrar entrevista", "¿Seguro que quieres borrar la entrevista del "
                + Formatos.fecha(entrevista.getFecha()) + "?")) {
            return;
        }
        try {
            entrevistaService.borrar(entrevista.getId());
            cargarEntrevistas();
        } catch (RuntimeException e) {
            Dialogos.error("No se ha podido borrar la entrevista", e.getMessage());
        }
    }

    private void abrirDialogoEntrevista(String titulo) {
        NavegadorEscenas.abrirDialogo("entrevista-dialogo.fxml", titulo);
        ContextoApp.getInstance().getDatos().remove(ContextoApp.ENTREVISTA);
        cargarEntrevistas();
    }
}
