package es.tracker.ui.comun;

import es.tracker.ui.Servicios;
import es.tracker.ui.controlador.AsistenteIaControlador;
import es.tracker.ui.controlador.ContactosControlador;
import es.tracker.ui.controlador.EmpresasControlador;
import es.tracker.ui.controlador.EntrevistaDialogoControlador;
import es.tracker.ui.controlador.EntrevistasControlador;
import es.tracker.ui.controlador.EstadisticasControlador;
import es.tracker.ui.controlador.LayoutControlador;
import es.tracker.ui.controlador.OfertaDetalleControlador;
import es.tracker.ui.controlador.OfertaFormularioControlador;
import es.tracker.ui.controlador.OfertasControlador;
import javafx.application.HostServices;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Navegacion entre las vistas FXML (el SceneNavigator del proyecto de clase).
 * Hay un unico {@link Stage} con el menu lateral, y cada vista se carga en la zona
 * central. Los controladores se crean con una factoria que les pasa por el
 * constructor los servicios que necesita cada uno (inyeccion de dependencias).
 * Todos sus miembros son estaticos.
 */
public final class NavegadorEscenas {

    private static final String CARPETA_VISTAS = "/es/tracker/ui/views/";
    private static final String HOJA_ESTILOS = "/es/tracker/ui/css/tracker.css";

    private static Stage stage;
    private static Servicios servicios;
    private static HostServices hostServices;
    private static StackPane zonaCentral;

    private NavegadorEscenas() {
    }

    /**
     * Registra el escenario principal de la aplicacion.
     *
     * @param stage el Stage principal
     */
    public static void setStage(Stage stage) {
        NavegadorEscenas.stage = stage;
    }

    /**
     * Registra los servicios que se inyectan en los controladores.
     *
     * @param servicios los servicios de la aplicacion
     */
    public static void setServicios(Servicios servicios) {
        NavegadorEscenas.servicios = servicios;
    }

    /**
     * Registra los servicios del sistema para abrir enlaces en el navegador web.
     *
     * @param hostServices los HostServices de la aplicacion
     */
    public static void setHostServices(HostServices hostServices) {
        NavegadorEscenas.hostServices = hostServices;
    }

    /**
     * Carga el layout con el menu lateral, lo pone en el escenario y muestra el listado de candidaturas.
     */
    public static void iniciar() {
        FXMLLoader cargador = crearCargador("layout.fxml");
        Scene scene = new Scene(cargar(cargador), 1240, 780);
        scene.getStylesheets().add(NavegadorEscenas.class.getResource(HOJA_ESTILOS).toExternalForm());
        LayoutControlador layout = cargador.getController();
        zonaCentral = layout.getZonaCentral();
        stage.setScene(scene);
        navegarA("ofertas.fxml", "Candidaturas");
    }

    /**
     * Carga una vista en la zona central y cambia el titulo de la ventana.
     *
     * @param fxml   nombre del archivo FXML (dentro de views/)
     * @param titulo texto que se añade al titulo de la ventana
     */
    public static void navegarA(String fxml, String titulo) {
        zonaCentral.getChildren().setAll(cargar(crearCargador(fxml)));
        stage.setTitle("Tracker de Candidaturas · " + titulo);
    }

    /**
     * Abre una vista en una ventana modal y espera a que se cierre.
     *
     * @param fxml   nombre del archivo FXML (dentro de views/)
     * @param titulo titulo de la ventana
     */
    public static void abrirDialogo(String fxml, String titulo) {
        Scene scene = new Scene(cargar(crearCargador(fxml)));
        scene.getStylesheets().addAll(stage.getScene().getStylesheets());
        Stage dialogo = new Stage();
        dialogo.setTitle(titulo);
        dialogo.initOwner(stage);
        dialogo.initModality(Modality.WINDOW_MODAL);
        dialogo.setScene(scene);
        dialogo.showAndWait();
    }

    /**
     * Abre una direccion web en el navegador del sistema.
     *
     * @param url la direccion
     */
    public static void abrirEnlace(String url) {
        hostServices.showDocument(url);
    }

    private static FXMLLoader crearCargador(String fxml) {
        FXMLLoader cargador = new FXMLLoader(NavegadorEscenas.class.getResource(CARPETA_VISTAS + fxml));
        cargador.setControllerFactory(tipo -> switch (fxml) {
            case "layout.fxml" -> new LayoutControlador();
            case "ofertas.fxml" -> new OfertasControlador(servicios.ofertas(), servicios.empresas());
            case "oferta-detalle.fxml" -> new OfertaDetalleControlador(servicios.ofertas(), servicios.entrevistas(),
                    servicios.notas(), servicios.contactos());
            case "oferta-formulario.fxml" -> new OfertaFormularioControlador(servicios.ofertas(), servicios.empresas());
            case "empresas.fxml" -> new EmpresasControlador(servicios.empresas());
            case "entrevistas.fxml" -> new EntrevistasControlador(servicios.entrevistas(), servicios.ofertas());
            case "entrevista-dialogo.fxml" -> new EntrevistaDialogoControlador(servicios.entrevistas());
            case "contactos.fxml" -> new ContactosControlador(servicios.contactos(), servicios.empresas());
            case "estadisticas.fxml" -> new EstadisticasControlador(servicios.estadisticas());
            case "asistente-ia.fxml" -> new AsistenteIaControlador(servicios.generador(), servicios.entrevistas(),
                    servicios.notas(), servicios.contactos());
            default -> throw new IllegalArgumentException("Vista no soportada: " + fxml);
        });
        return cargador;
    }

    private static Parent cargar(FXMLLoader cargador) {
        try {
            return cargador.load();
        } catch (IOException e) {
            throw new IllegalStateException("No se ha podido cargar la pantalla " + cargador.getLocation(), e);
        }
    }
}
