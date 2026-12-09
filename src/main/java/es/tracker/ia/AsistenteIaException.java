package es.tracker.ia;

/**
 * Error al pedir un texto al asistente de IA: Ollama apagado, modelo sin
 * descargar, tiempo de espera agotado o respuesta vacia. Lleva un mensaje
 * claro para enseñarlo en la interfaz.
 */
public class AsistenteIaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Crea la excepcion.
     *
     * @param mensaje explicacion del error para el usuario
     * @param causa   el error original, puede ser null
     */
    public AsistenteIaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
