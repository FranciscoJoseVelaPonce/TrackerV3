package es.tracker.ia;

/**
 * Da acceso a un modelo de IA (el ModelProvider del proyecto de clase). Separarlo
 * permite cambiar de modelo o de servidor sin tocar {@link GeneradorService}, y
 * probar el generador con un modelo simulado.
 */
public interface ProveedorModelo {

    /**
     * Manda un texto al modelo y devuelve su respuesta.
     *
     * @param prompt el texto que se le pide al modelo
     * @return la respuesta del modelo
     * @throws AsistenteIaException si el modelo no responde o no devuelve texto
     */
    String chat(String prompt);

    /**
     * Nombre del modelo, para enseñarlo en la interfaz.
     *
     * @return por ejemplo "llama3.2"
     */
    String getNombreModelo();
}
