package es.tracker.ia;

import es.tracker.config.ConfiguracionIa;
import io.github.ollama4j.Ollama;
import io.github.ollama4j.exceptions.OllamaException;
import io.github.ollama4j.models.generate.OllamaGenerateRequest;
import io.github.ollama4j.models.request.ThinkMode;
import io.github.ollama4j.models.response.OllamaResult;

/**
 * Proveedor de un modelo de IA local servido por Ollama, usando la libreria Ollama4j.
 * La direccion de Ollama, el modelo y el tiempo de espera salen de config.properties.
 */
public class ProveedorModeloOllama implements ProveedorModelo {

    private final Ollama ollama;
    private final ConfiguracionIa configuracion;

    /**
     * Prepara el cliente de Ollama.
     *
     * @param configuracion direccion de Ollama, modelo y tiempo de espera
     */
    public ProveedorModeloOllama(ConfiguracionIa configuracion) {
        this.configuracion = configuracion;
        this.ollama = new Ollama(configuracion.host());
        this.ollama.setRequestTimeoutSeconds(configuracion.segundosEspera());
    }

    @Override
    public String chat(String prompt) {
        OllamaGenerateRequest peticion = OllamaGenerateRequest.builder()
                .withModel(configuracion.modelo())
                .withPrompt(prompt)
                .withThink(ThinkMode.DISABLED)
                .build();
        OllamaResult resultado;
        try {
            resultado = ollama.generate(peticion, null);
        } catch (OllamaException e) {
            throw new AsistenteIaException("No se ha podido hablar con Ollama en " + configuracion.host()
                    + ". Comprueba que está arrancado y que el modelo «" + configuracion.modelo()
                    + "» está descargado (ollama pull " + configuracion.modelo() + ").", e);
        }
        String respuesta = resultado.getResponse();
        if (respuesta == null || respuesta.isBlank()) {
            throw new AsistenteIaException("El modelo no ha devuelto texto. Inténtalo otra vez.", null);
        }
        return respuesta.strip();
    }

    @Override
    public String getNombreModelo() {
        return configuracion.modelo();
    }
}
