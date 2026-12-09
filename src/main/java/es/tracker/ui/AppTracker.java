package es.tracker.ui;

import es.tracker.config.ConfiguracionBD;
import es.tracker.config.ConfiguracionIa;
import es.tracker.config.FabricaSesiones;
import es.tracker.ia.GeneradorService;
import es.tracker.ia.ProveedorModeloOllama;
import es.tracker.repositorio.LectorCsvOfertas;
import es.tracker.repositorio.RepositorioContactos;
import es.tracker.repositorio.RepositorioEmpresas;
import es.tracker.repositorio.RepositorioEntrevistas;
import es.tracker.repositorio.RepositorioEstadisticas;
import es.tracker.repositorio.RepositorioNotas;
import es.tracker.repositorio.RepositorioOfertas;
import es.tracker.servicio.ContactoService;
import es.tracker.servicio.EmpresaService;
import es.tracker.servicio.EntrevistaService;
import es.tracker.servicio.EstadisticasService;
import es.tracker.servicio.NotaService;
import es.tracker.servicio.OfertaService;
import es.tracker.ui.comun.NavegadorEscenas;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import org.hibernate.SessionFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;

/**
 * Clase principal de la aplicacion JavaFX. Lee la configuracion, crea el
 * SessionFactory de Hibernate (que crea o actualiza las tablas), junta
 * repositorios y servicios, prepara el navegador de escenas y muestra la
 * ventana principal. Al salir cierra el SessionFactory.
 */
public class AppTracker extends Application {

    /** Archivo con la configuracion de la base de datos y de Ollama. */
    public static final Path ARCHIVO_CONFIGURACION = Path.of("config.properties");

    /**
     * Punto de entrada de JavaFX. Si no se puede conectar con la base de datos lo
     * avisa con un mensaje y se cierra sin enseñar trazas.
     *
     * @param stage el escenario principal que crea JavaFX
     */
    @Override
    public void start(Stage stage) {
        Servicios servicios;
        try {
            servicios = crearServicios();
        } catch (IOException | RuntimeException e) {
            Dialogos.error("No se puede conectar con la base de datos",
                    e.getMessage() + "\n\nComprueba que MySQL está arrancado y revisa config.properties.");
            Platform.exit();
            return;
        }
        NavegadorEscenas.setStage(stage);
        NavegadorEscenas.setServicios(servicios);
        NavegadorEscenas.setHostServices(getHostServices());
        NavegadorEscenas.iniciar();
        stage.setMinWidth(1040);
        stage.setMinHeight(660);
        stage.show();
    }

    /**
     * Cierra el SessionFactory de Hibernate y con el las conexiones a la base de datos.
     */
    @Override
    public void stop() {
        FabricaSesiones.cerrar();
    }

    private static Servicios crearServicios() throws IOException {
        Map<String, String> entorno = System.getenv();
        FabricaSesiones.iniciar(ConfiguracionBD.cargar(ARCHIVO_CONFIGURACION, entorno));
        SessionFactory sf = FabricaSesiones.getSessionFactory();
        Clock reloj = Clock.systemDefaultZone();
        RepositorioEmpresas repositorioEmpresas = new RepositorioEmpresas(sf);
        return new Servicios(
                new OfertaService(sf, new RepositorioOfertas(sf), repositorioEmpresas, new LectorCsvOfertas(), reloj),
                new EmpresaService(sf, repositorioEmpresas),
                new EntrevistaService(sf, new RepositorioEntrevistas(sf)),
                new NotaService(sf, new RepositorioNotas(sf), reloj),
                new ContactoService(sf, new RepositorioContactos(sf), reloj),
                new EstadisticasService(sf, new RepositorioEstadisticas(sf)),
                new GeneradorService(new ProveedorModeloOllama(ConfiguracionIa.cargar(ARCHIVO_CONFIGURACION, entorno))));
    }
}
