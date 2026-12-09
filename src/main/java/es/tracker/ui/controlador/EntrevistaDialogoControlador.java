package es.tracker.ui.controlador;

import es.tracker.modelo.Entrevista;
import es.tracker.modelo.Oferta;
import es.tracker.modelo.ResultadoEntrevista;
import es.tracker.modelo.TipoEntrevista;
import es.tracker.servicio.EntrevistaService;
import es.tracker.ui.Formatos;
import es.tracker.ui.comun.ContextoApp;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

/**
 * Controlador del dialogo para añadir o editar una entrevista desde el detalle de
 * una candidatura. La candidatura y, si se edita, la entrevista llegan por el {@link ContextoApp}.
 */
public class EntrevistaDialogoControlador implements Initializable {

    private final EntrevistaService entrevistaService;
    private Oferta oferta;
    private Entrevista entrevistaEditada;

    @FXML
    private Label lblTitulo;
    @FXML
    private Label lblOferta;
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
     * Crea el controlador inyectando el servicio que usa.
     *
     * @param entrevistaService servicio de entrevistas
     */
    public EntrevistaDialogoControlador(EntrevistaService entrevistaService) {
        this.entrevistaService = entrevistaService;
    }

    /**
     * Se ejecuta al cargar el FXML: prepara los campos y los rellena con la entrevista
     * del contexto si se esta editando.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cmbTipo.setItems(FXCollections.observableArrayList(TipoEntrevista.values()));
        cmbResultado.setItems(FXCollections.observableArrayList(ResultadoEntrevista.values()));
        Formatos.textoSiVacio(cmbTipo);
        Formatos.prepararFecha(dpFecha);
        btnGuardar.disableProperty().bind(cmbTipo.valueProperty().isNull().or(cmbResultado.valueProperty().isNull()));

        oferta = (Oferta) ContextoApp.getInstance().get(ContextoApp.OFERTA);
        lblOferta.setText(oferta.toString());
        if (ContextoApp.getInstance().getDatos().containsKey(ContextoApp.ENTREVISTA)) {
            entrevistaEditada = (Entrevista) ContextoApp.getInstance().get(ContextoApp.ENTREVISTA);
            lblTitulo.setText("Editar entrevista");
            dpFecha.setValue(entrevistaEditada.getFecha());
            cmbTipo.setValue(entrevistaEditada.getTipo());
            cmbResultado.setValue(entrevistaEditada.getResultado());
            txtNotas.setText(entrevistaEditada.getNotas());
        } else {
            lblTitulo.setText("Nueva entrevista");
            dpFecha.setValue(LocalDate.now());
            cmbResultado.setValue(ResultadoEntrevista.PENDIENTE);
        }
    }

    /**
     * Guarda la entrevista y cierra el dialogo; si hay un error lo enseña en el formulario.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onGuardar(ActionEvent actionEvent) {
        try {
            Entrevista entrevista = new Entrevista();
            entrevista.setId(entrevistaEditada == null ? null : entrevistaEditada.getId());
            entrevista.setOferta(oferta);
            entrevista.setFecha(Formatos.leerFecha(dpFecha));
            entrevista.setTipo(cmbTipo.getValue());
            entrevista.setResultado(cmbResultado.getValue());
            entrevista.setNotas(txtNotas.getText());
            if (entrevistaEditada == null) {
                entrevistaService.crear(entrevista);
            } else {
                entrevistaService.actualizar(entrevista);
            }
            cerrar();
        } catch (RuntimeException e) {
            lblError.setText(e.getMessage());
        }
    }

    /**
     * Cierra el dialogo sin guardar.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onCancelar(ActionEvent actionEvent) {
        cerrar();
    }

    private void cerrar() {
        ((Stage) btnGuardar.getScene().getWindow()).close();
    }
}
