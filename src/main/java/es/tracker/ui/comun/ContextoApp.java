package es.tracker.ui.comun;

import javafx.collections.FXCollections;
import javafx.collections.ObservableMap;

/**
 * Contenedor de datos compartidos entre pantallas, implementado como singleton
 * (el AppContext del proyecto de clase). Sirve para pasar, por ejemplo, la
 * candidatura elegida en el listado a la pantalla de detalle. Los datos se
 * guardan en un {@link ObservableMap} para que JavaFX pueda observar los cambios.
 */
public class ContextoApp {

    /** Clave de la candidatura con la que se esta trabajando. */
    public static final String OFERTA = "oferta";
    /** Clave de la entrevista que se va a editar en el dialogo. */
    public static final String ENTREVISTA = "entrevista";

    private static final ContextoApp INSTANCIA = new ContextoApp();

    private final ObservableMap<String, Object> datos = FXCollections.observableHashMap();

    private ContextoApp() {
    }

    /**
     * Devuelve la instancia unica del contexto.
     *
     * @return el contexto compartido
     */
    public static ContextoApp getInstance() {
        return INSTANCIA;
    }

    /**
     * Devuelve el mapa observable con todos los datos compartidos.
     *
     * @return el mapa de datos
     */
    public ObservableMap<String, Object> getDatos() {
        return datos;
    }

    /**
     * Obtiene el valor guardado con una clave.
     *
     * @param clave la clave
     * @return el valor, o null si no hay ninguno
     */
    public Object get(String clave) {
        return datos.get(clave);
    }

    /**
     * Guarda o cambia el valor de una clave.
     *
     * @param clave la clave
     * @param valor el valor
     */
    public void put(String clave, Object valor) {
        datos.put(clave, valor);
    }
}
