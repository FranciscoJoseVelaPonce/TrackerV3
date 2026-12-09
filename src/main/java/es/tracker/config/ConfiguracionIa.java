package es.tracker.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

/**
 * Datos para hablar con Ollama, el servidor de IA local. Se leen de
 * config.properties y se pueden cambiar con variables de entorno.
 *
 * @param host            direccion de Ollama, por ejemplo http://localhost:11434
 * @param modelo          modelo que se usa, por ejemplo llama3.2
 * @param segundosEspera  segundos maximos que se espera la respuesta
 */
public record ConfiguracionIa(String host, String modelo, long segundosEspera) {

    /** Variable de entorno que, si existe, sustituye a ollama.host. */
    public static final String VARIABLE_HOST = "TRACKER_OLLAMA_HOST";
    /** Variable de entorno que, si existe, sustituye a ollama.model. */
    public static final String VARIABLE_MODELO = "TRACKER_OLLAMA_MODEL";

    /**
     * Pone valores por defecto a lo que falte.
     *
     * @throws IllegalStateException si el tiempo de espera no es positivo
     */
    public ConfiguracionIa {
        host = host == null || host.isBlank() ? "http://localhost:11434" : host.strip();
        modelo = modelo == null || modelo.isBlank() ? "llama3.2" : modelo.strip();
        if (segundosEspera <= 0) {
            throw new IllegalStateException("ollama.timeoutSeconds tiene que ser mayor que 0.");
        }
    }

    /**
     * Lee la configuracion del archivo indicado y aplica encima las variables de entorno.
     *
     * @param archivo el config.properties
     * @param entorno las variables de entorno (normalmente System.getenv())
     * @return la configuracion que hay que usar
     * @throws IOException si el archivo existe pero no se puede leer
     */
    public static ConfiguracionIa cargar(Path archivo, Map<String, String> entorno) throws IOException {
        Properties propiedades = new Properties();
        if (Files.exists(archivo)) {
            try (Reader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
                propiedades.load(lector);
            }
        }
        String segundos = propiedades.getProperty("ollama.timeoutSeconds", "120").strip();
        try {
            return new ConfiguracionIa(
                    entorno.getOrDefault(VARIABLE_HOST, propiedades.getProperty("ollama.host")),
                    entorno.getOrDefault(VARIABLE_MODELO, propiedades.getProperty("ollama.model")),
                    Long.parseLong(segundos));
        } catch (NumberFormatException e) {
            throw new IllegalStateException("ollama.timeoutSeconds tiene que ser un número entero.", e);
        }
    }
}
