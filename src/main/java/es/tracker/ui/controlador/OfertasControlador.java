package es.tracker.ui.controlador;

import es.tracker.modelo.Empresa;
import es.tracker.modelo.Estado;
import es.tracker.modelo.FiltroOferta;
import es.tracker.modelo.Oferta;
import es.tracker.servicio.EmpresaService;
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
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Function;

/**
 * Controlador del listado de candidaturas: tabla ordenable, filtros combinables,
 * cambio de estado desde la tabla, borrar, importar el CSV y abrir el detalle o el
 * formulario. La candidatura elegida se pasa a las otras vistas con el {@link ContextoApp}.
 */
public class OfertasControlador implements Initializable {

    private final OfertaService ofertaService;
    private final EmpresaService empresaService;
    private final ObservableList<Oferta> ofertas = FXCollections.observableArrayList();

    @FXML
    private Label lblResumen;
    @FXML
    private TextField txtBuscar;
    @FXML
    private ComboBox<Estado> cmbEstado;
    @FXML
    private ComboBox<Empresa> cmbEmpresa;
    @FXML
    private TextField txtSalarioMin;
    @FXML
    private TextField txtSalarioMax;
    @FXML
    private DatePicker dpDesde;
    @FXML
    private DatePicker dpHasta;
    @FXML
    private Label lblErrorFiltro;
    @FXML
    private TableView<Oferta> tblOfertas;
    @FXML
    private TableColumn<Oferta, Integer> colId;
    @FXML
    private TableColumn<Oferta, String> colTitulo;
    @FXML
    private TableColumn<Oferta, String> colEmpresa;
    @FXML
    private TableColumn<Oferta, Estado> colEstado;
    @FXML
    private TableColumn<Oferta, LocalDate> colFecha;
    @FXML
    private TableColumn<Oferta, Double> colSalario;
    @FXML
    private Button btnVer;
    @FXML
    private Button btnEditar;
    @FXML
    private Button btnBorrar;

    /**
     * Crea el controlador inyectando los servicios que usa.
     *
     * @param ofertaService  servicio de candidaturas
     * @param empresaService servicio de empresas, para el filtro por empresa
     */
    public OfertasControlador(OfertaService ofertaService, EmpresaService empresaService) {
        this.ofertaService = ofertaService;
        this.empresaService = empresaService;
    }

    /**
     * Se ejecuta al cargar el FXML: prepara la tabla y los filtros y carga las candidaturas.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        prepararTabla();
        prepararFiltros();
        cargarEmpresas();
        buscar();
    }

    private void prepararTabla() {
        colId.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getId()));
        colTitulo.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().getTitulo()));
        colEmpresa.setCellValueFactory(celda -> new ReadOnlyStringWrapper(celda.getValue().getEmpresa().getNombre()));
        colEstado.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getEstado()));
        colEstado.setCellFactory(columna -> new CeldaEstado());
        colFecha.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getFechaPostulacion()));
        colFecha.setCellFactory(columna -> Formatos.celdaFecha());
        colSalario.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().getSalario()));
        colSalario.setCellFactory(columna -> celdaTexto(Formatos::salario));
        colSalario.setComparator(Comparator.nullsFirst(Comparator.naturalOrder()));

        SortedList<Oferta> ordenadas = new SortedList<>(ofertas);
        ordenadas.comparatorProperty().bind(tblOfertas.comparatorProperty());
        tblOfertas.setItems(ordenadas);
        tblOfertas.setPlaceholder(new Label("No hay candidaturas que coincidan con los filtros."));
        tblOfertas.setRowFactory(tabla -> {
            TableRow<Oferta> fila = new TableRow<>();
            fila.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !fila.isEmpty()) {
                    abrirDetalle(fila.getItem());
                }
            });
            return fila;
        });

        BooleanBinding nadaSeleccionado = tblOfertas.getSelectionModel().selectedItemProperty().isNull();
        btnVer.disableProperty().bind(nadaSeleccionado);
        btnEditar.disableProperty().bind(nadaSeleccionado);
        btnBorrar.disableProperty().bind(nadaSeleccionado);
    }

    private void prepararFiltros() {
        cmbEstado.setItems(FXCollections.observableArrayList(Estado.values()));
        Formatos.textoSiVacio(cmbEstado);
        Formatos.textoSiVacio(cmbEmpresa);
        Formatos.prepararFecha(dpDesde);
        Formatos.prepararFecha(dpHasta);

        txtBuscar.textProperty().addListener((observable, antes, ahora) -> buscar());
        txtSalarioMin.textProperty().addListener((observable, antes, ahora) -> buscar());
        txtSalarioMax.textProperty().addListener((observable, antes, ahora) -> buscar());
        cmbEstado.valueProperty().addListener((observable, antes, ahora) -> buscar());
        cmbEmpresa.valueProperty().addListener((observable, antes, ahora) -> buscar());
        dpDesde.valueProperty().addListener((observable, antes, ahora) -> buscar());
        dpHasta.valueProperty().addListener((observable, antes, ahora) -> buscar());
    }

    private void cargarEmpresas() {
        try {
            cmbEmpresa.setItems(FXCollections.observableArrayList(empresaService.listar()));
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar las empresas", e.getMessage());
        }
    }

    private void buscar() {
        FiltroOferta filtro;
        try {
            Empresa empresa = cmbEmpresa.getValue();
            filtro = new FiltroOferta(
                    txtBuscar.getText(),
                    cmbEstado.getValue(),
                    empresa == null ? null : empresa.getId(),
                    Formatos.leerSalario(txtSalarioMin.getText()),
                    Formatos.leerSalario(txtSalarioMax.getText()),
                    dpDesde.getValue(),
                    dpHasta.getValue());
        } catch (IllegalArgumentException e) {
            lblErrorFiltro.setText(e.getMessage());
            return;
        }
        lblErrorFiltro.setText("");
        try {
            ofertas.setAll(ofertaService.buscar(filtro));
            actualizarResumen();
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido cargar las candidaturas", e.getMessage());
        }
    }

    private void actualizarResumen() {
        long pendientes = ofertas.stream().filter(oferta -> oferta.getEstado() == Estado.PENDIENTE).count();
        long enEntrevista = ofertas.stream().filter(oferta -> oferta.getEstado() == Estado.ENTREVISTA).count();
        lblResumen.setText(ofertas.size() + " candidaturas · " + pendientes + " pendientes · "
                + enEntrevista + " en entrevista");
    }

    /**
     * Quita todos los filtros y vuelve a cargar todas las candidaturas.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onLimpiarFiltros(ActionEvent actionEvent) {
        txtBuscar.clear();
        txtSalarioMin.clear();
        txtSalarioMax.clear();
        cmbEstado.setValue(null);
        cmbEmpresa.setValue(null);
        dpDesde.setValue(null);
        dpHasta.setValue(null);
        buscar();
    }

    /**
     * Abre el formulario vacio para dar de alta una candidatura.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onNueva(ActionEvent actionEvent) {
        ContextoApp.getInstance().getDatos().remove(ContextoApp.OFERTA);
        NavegadorEscenas.navegarA("oferta-formulario.fxml", "Nueva candidatura");
    }

    /**
     * Abre el detalle de la candidatura elegida.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onVer(ActionEvent actionEvent) {
        abrirDetalle(tblOfertas.getSelectionModel().getSelectedItem());
    }

    /**
     * Abre el formulario con los datos de la candidatura elegida para editarla.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onEditar(ActionEvent actionEvent) {
        ContextoApp.getInstance().put(ContextoApp.OFERTA, tblOfertas.getSelectionModel().getSelectedItem());
        NavegadorEscenas.navegarA("oferta-formulario.fxml", "Editar candidatura");
    }

    /**
     * Borra la candidatura elegida despues de pedir confirmacion.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onBorrar(ActionEvent actionEvent) {
        Oferta oferta = tblOfertas.getSelectionModel().getSelectedItem();
        if (!Dialogos.confirmar("Borrar candidatura", "¿Seguro que quieres borrar «" + oferta.getTitulo() + "» de "
                + oferta.getEmpresa().getNombre() + "? También se borrarán sus entrevistas y sus notas.")) {
            return;
        }
        try {
            ofertaService.borrar(oferta.getId());
            buscar();
        } catch (RuntimeException e) {
            Dialogos.error("No se ha podido borrar la candidatura", e.getMessage());
        }
    }

    /**
     * Importa las candidaturas de un CSV de la v1.0 que elige el usuario.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onImportar(ActionEvent actionEvent) {
        FileChooser selector = new FileChooser();
        selector.setTitle("Importar candidaturas");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (separado por ;)", "*.csv"));
        File archivo = selector.showOpenDialog(tblOfertas.getScene().getWindow());
        if (archivo == null) {
            return;
        }
        try {
            OfertaService.ResultadoImportacion resultado = ofertaService.importar(archivo.toPath());
            String mensaje = "Candidaturas importadas: " + resultado.importadas()
                    + "\nEmpresas nuevas: " + resultado.empresasCreadas();
            if (!resultado.lineasNoValidas().isEmpty()) {
                mensaje += "\nLíneas no válidas que se han saltado: " + resultado.lineasNoValidas();
            }
            Dialogos.informacion("Importación terminada", mensaje);
            cargarEmpresas();
            buscar();
        } catch (IOException | RuntimeException e) {
            Dialogos.error("No se ha podido importar el archivo", e.getMessage());
        }
    }

    private void abrirDetalle(Oferta oferta) {
        ContextoApp.getInstance().put(ContextoApp.OFERTA, oferta);
        NavegadorEscenas.navegarA("oferta-detalle.fxml", oferta.getTitulo());
    }

    private void cambiarEstado(Oferta oferta, Estado nuevo) {
        try {
            ofertaService.cambiarEstado(oferta.getId(), nuevo);
            oferta.setEstado(nuevo);
            actualizarResumen();
        } catch (RuntimeException e) {
            Dialogos.error("No se ha podido cambiar el estado", e.getMessage());
            buscar();
        }
    }

    private static <T> TableCell<Oferta, T> celdaTexto(Function<T, String> formato) {
        return new TableCell<>() {
            @Override
            protected void updateItem(T valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia ? null : formato.apply(valor));
            }
        };
    }

    private final class CeldaEstado extends TableCell<Oferta, Estado> {

        private final ComboBox<Estado> desplegable = new ComboBox<>(FXCollections.observableArrayList(Estado.values()));
        private boolean actualizando;

        private CeldaEstado() {
            desplegable.getStyleClass().add("combo-estado");
            desplegable.setAccessibleText("Estado de la candidatura");
            desplegable.valueProperty().addListener((observable, antes, ahora) -> {
                pintar(ahora);
                if (!actualizando && ahora != null && antes != null && getTableRow().getItem() != null) {
                    cambiarEstado(getTableRow().getItem(), ahora);
                }
            });
        }

        @Override
        protected void updateItem(Estado estado, boolean vacia) {
            super.updateItem(estado, vacia);
            if (vacia || estado == null) {
                setGraphic(null);
                return;
            }
            actualizando = true;
            desplegable.setValue(estado);
            actualizando = false;
            setGraphic(desplegable);
        }

        private void pintar(Estado estado) {
            desplegable.getStyleClass().removeIf(clase -> clase.startsWith("estado-"));
            if (estado != null) {
                desplegable.getStyleClass().add("estado-" + estado.texto());
            }
        }
    }
}
