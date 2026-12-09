package es.tracker.ui.controlador;

import es.tracker.ia.GeneradorService;
import es.tracker.modelo.Contacto;
import es.tracker.modelo.Entrevista;
import es.tracker.modelo.Nota;
import es.tracker.modelo.Oferta;
import es.tracker.servicio.ContactoService;
import es.tracker.servicio.EntrevistaService;
import es.tracker.servicio.NotaService;
import es.tracker.ui.comun.ContextoApp;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;

/**
 * Controlador del dialogo del asistente de IA. La candidatura llega por el
 * {@link ContextoApp}. La carta se pide al modelo en segundo plano con
 * {@link CompletableFuture}, como en el proyecto HelloIAFx de clase, y la
 * respuesta se pinta en el hilo de JavaFX con Platform.runLater, asi la ventana
 * no se queda congelada. El estado "generando" es una propiedad enlazada con los
 * botones y con la capa de espera.
 */
public class AsistenteIaControlador implements Initializable {

    private final GeneradorService generadorService;
    private final EntrevistaService entrevistaService;
    private final NotaService notaService;
    private final ContactoService contactoService;
    private final BooleanProperty generando = new SimpleBooleanProperty(false);
    private Oferta oferta;
    private List<Entrevista> entrevistas;
    private List<Nota> notas;
    private List<Contacto> contactos;

    @FXML
    private Label lblOferta;
    @FXML
    private Label lblModelo;
    @FXML
    private TextArea txtCarta;
    @FXML
    private VBox panelEspera;
    @FXML
    private Label lblError;
    @FXML
    private Button btnGenerar;
    @FXML
    private Button btnCopiar;

    /**
     * Crea el controlador inyectando los servicios que usa.
     *
     * @param generadorService  generador de textos con IA
     * @param entrevistaService servicio de entrevistas, para darle contexto al modelo
     * @param notaService       servicio de notas, para darle contexto al modelo
     * @param contactoService   servicio de contactos, para darle contexto al modelo
     */
    public AsistenteIaControlador(GeneradorService generadorService, EntrevistaService entrevistaService,
                                  NotaService notaService, ContactoService contactoService) {
        this.generadorService = generadorService;
        this.entrevistaService = entrevistaService;
        this.notaService = notaService;
        this.contactoService = contactoService;
    }

    /**
     * Se ejecuta al cargar el FXML: enlaza los botones con el estado "generando",
     * lee la candidatura del contexto con sus datos y empieza a generar la carta.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        panelEspera.visibleProperty().bind(generando);
        txtCarta.disableProperty().bind(generando);
        btnGenerar.disableProperty().bind(generando);
        btnCopiar.disableProperty().bind(generando.or(txtCarta.textProperty().isEmpty()));
        lblModelo.setText("Modelo: " + generadorService.getNombreModelo() + " (Ollama, en tu ordenador)");

        oferta = (Oferta) ContextoApp.getInstance().get(ContextoApp.OFERTA);
        lblOferta.setText(oferta.toString());
        try {
            entrevistas = entrevistaService.deOferta(oferta.getId());
            notas = notaService.deOferta(oferta.getId());
            contactos = contactoService.deEmpresa(oferta.getEmpresa().getId());
        } catch (RuntimeException e) {
            lblError.setText(e.getMessage());
            return;
        }
        generar();
    }

    private void generar() {
        lblError.setText("");
        btnCopiar.setText("_Copiar");
        generando.set(true);
        CompletableFuture.supplyAsync(() ->
                generadorService.generarCartaPresentacion(oferta, entrevistas, notas, contactos)
        ).thenAccept(carta -> Platform.runLater(() -> {
            txtCarta.setText(carta);
            generando.set(false);
        })).exceptionally(e -> {
            Platform.runLater(() -> {
                lblError.setText(e.getCause() == null ? e.getMessage() : e.getCause().getMessage());
                generando.set(false);
            });
            return null;
        });
    }

    /**
     * Pide otra version de la carta al modelo.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onGenerar(ActionEvent actionEvent) {
        generar();
    }

    /**
     * Copia la carta al portapapeles.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onCopiar(ActionEvent actionEvent) {
        ClipboardContent contenido = new ClipboardContent();
        contenido.putString(txtCarta.getText());
        Clipboard.getSystemClipboard().setContent(contenido);
        btnCopiar.setText("¡Copiada!");
    }

    /**
     * Cierra el dialogo.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onCerrar(ActionEvent actionEvent) {
        ((Stage) txtCarta.getScene().getWindow()).close();
    }
}
