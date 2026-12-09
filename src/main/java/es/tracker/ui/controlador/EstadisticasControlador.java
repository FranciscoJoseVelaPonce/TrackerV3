package es.tracker.ui.controlador;

import es.tracker.modelo.ConteoPorEmpresa;
import es.tracker.modelo.ConteoPorEstado;
import es.tracker.modelo.ConteoPorMes;
import es.tracker.modelo.Estado;
import es.tracker.servicio.EstadisticasService;
import es.tracker.ui.Dialogos;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Panel de estadisticas: tarjetas con los numeros principales y una pestaña
 * por cada estadistica (por empresa, por estado y por mes) con graficos de
 * barras y una tabla resumen. Las series de los graficos y la tabla son
 * ObservableList, asi que al actualizarlas la pantalla se repinta sola.
 */
public class EstadisticasControlador implements Initializable {

    private static final DateTimeFormatter FORMATO_MES = DateTimeFormatter.ofPattern("MMM yyyy", Locale.forLanguageTag("es-ES"));

    private final EstadisticasService estadisticasService;
    private final ObservableList<ConteoPorEstado> estados = FXCollections.observableArrayList();
    private final XYChart.Series<String, Number> serieEmpresas = new XYChart.Series<>();
    private final XYChart.Series<String, Number> serieEstados = new XYChart.Series<>();
    private final XYChart.Series<String, Number> serieMeses = new XYChart.Series<>();

    @FXML
    private Label lblTotal;
    @FXML
    private Label lblExito;
    @FXML
    private Label lblEmpresas;
    @FXML
    private Label lblMejorMes;
    @FXML
    private BarChart<String, Number> graficoEmpresas;
    @FXML
    private NumberAxis ejeEmpresas;
    @FXML
    private TableView<ConteoPorEstado> tblEstados;
    @FXML
    private TableColumn<ConteoPorEstado, Estado> colEstado;
    @FXML
    private TableColumn<ConteoPorEstado, Long> colEstadoTotal;
    @FXML
    private TableColumn<ConteoPorEstado, String> colEstadoPorcentaje;
    @FXML
    private BarChart<String, Number> graficoEstados;
    @FXML
    private BarChart<String, Number> graficoMeses;
    @FXML
    private NumberAxis ejeMeses;

    /**
     * Crea el controlador inyectando el servicio que usa.
     *
     * @param estadisticasService servicio de estadisticas
     */
    public EstadisticasControlador(EstadisticasService estadisticasService) {
        this.estadisticasService = estadisticasService;
    }

    /**
     * Se ejecuta al cargar el FXML: prepara los graficos y la tabla y calcula las estadisticas.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        graficoEmpresas.setData(FXCollections.observableArrayList(List.of(serieEmpresas)));
        graficoEstados.setData(FXCollections.observableArrayList(List.of(serieEstados)));
        graficoMeses.setData(FXCollections.observableArrayList(List.of(serieMeses)));

        colEstado.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().estado()));
        colEstado.setCellFactory(columna -> new CeldaInsigniaEstado<>());
        colEstadoTotal.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(celda.getValue().total()));
        colEstadoPorcentaje.setCellValueFactory(celda -> new ReadOnlyStringWrapper(porcentaje(celda.getValue().porcentaje())));
        tblEstados.setItems(estados);
        tblEstados.setPlaceholder(new Label("Todavía no hay candidaturas."));

        cargar();
    }

    private void cargar() {
        try {
            List<ConteoPorEmpresa> porEmpresa = estadisticasService.ofertasPorEmpresa();
            List<ConteoPorMes> porMes = estadisticasService.ofertasPorMes();
            estados.setAll(estadisticasService.ofertasPorEstado());

            serieEmpresas.getData().setAll(porEmpresa.stream()
                    .map(fila -> new XYChart.Data<String, Number>(fila.empresa(), fila.total()))
                    .toList());
            serieEstados.getData().setAll(estados.stream()
                    .map(fila -> new XYChart.Data<String, Number>(fila.estado().toString(), fila.porcentaje()))
                    .toList());
            serieMeses.getData().setAll(porMes.stream()
                    .map(fila -> new XYChart.Data<String, Number>(fila.mes().format(FORMATO_MES), fila.total()))
                    .toList());
            ajustarEje(ejeEmpresas, porEmpresa.stream().mapToLong(ConteoPorEmpresa::total).max().orElse(0));
            ajustarEje(ejeMeses, porMes.stream().mapToLong(ConteoPorMes::total).max().orElse(0));

            lblTotal.setText(String.valueOf(estados.stream().mapToLong(ConteoPorEstado::total).sum()));
            lblExito.setText(porcentaje(estadisticasService.porcentajeExito()));
            lblEmpresas.setText(String.valueOf(porEmpresa.size()));
            lblMejorMes.setText(porMes.stream()
                    .max(Comparator.comparingLong(ConteoPorMes::total))
                    .map(fila -> fila.mes().format(FORMATO_MES) + " (" + fila.total() + ")")
                    .orElse("—"));
        } catch (RuntimeException e) {
            Dialogos.error("No se han podido calcular las estadísticas", e.getMessage());
        }
    }

    private static void ajustarEje(NumberAxis eje, long maximo) {
        eje.setAutoRanging(false);
        eje.setLowerBound(0);
        eje.setUpperBound(maximo + 1);
        eje.setTickUnit(maximo > 10 ? Math.ceil(maximo / 10.0) : 1);
    }

    private static String porcentaje(double valor) {
        return String.format(Locale.forLanguageTag("es-ES"), "%.1f %%", valor);
    }

    /**
     * Vuelve a calcular las estadisticas con los datos actuales.
     *
     * @param actionEvent evento del boton
     */
    @FXML
    public void onActualizar(ActionEvent actionEvent) {
        cargar();
    }
}
