package es.tracker.modelo;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Guarda el resultado de la entrevista en la base de datos como texto en minusculas
 * (por ejemplo "positivo"), igual que en la v2.0.
 */
@Converter
public class ConversorResultado implements AttributeConverter<ResultadoEntrevista, String> {

    /**
     * Pasa el resultado al texto de la columna.
     *
     * @param resultado el resultado
     * @return el texto que se guarda, o null
     */
    @Override
    public String convertToDatabaseColumn(ResultadoEntrevista resultado) {
        return resultado == null ? null : resultado.texto();
    }

    /**
     * Pasa el texto de la columna al resultado.
     *
     * @param texto el texto guardado
     * @return el resultado, o null
     */
    @Override
    public ResultadoEntrevista convertToEntityAttribute(String texto) {
        return texto == null ? null : ResultadoEntrevista.desdeTexto(texto);
    }
}
