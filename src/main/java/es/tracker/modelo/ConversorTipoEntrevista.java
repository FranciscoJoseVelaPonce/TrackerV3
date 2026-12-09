package es.tracker.modelo;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Guarda el tipo de entrevista en la base de datos como texto en minusculas
 * (por ejemplo "técnica"), igual que en la v2.0.
 */
@Converter
public class ConversorTipoEntrevista implements AttributeConverter<TipoEntrevista, String> {

    /**
     * Pasa el tipo al texto de la columna.
     *
     * @param tipo el tipo de entrevista
     * @return el texto que se guarda, o null
     */
    @Override
    public String convertToDatabaseColumn(TipoEntrevista tipo) {
        return tipo == null ? null : tipo.texto();
    }

    /**
     * Pasa el texto de la columna al tipo.
     *
     * @param texto el texto guardado
     * @return el tipo de entrevista, o null
     */
    @Override
    public TipoEntrevista convertToEntityAttribute(String texto) {
        return texto == null ? null : TipoEntrevista.desdeTexto(texto);
    }
}
