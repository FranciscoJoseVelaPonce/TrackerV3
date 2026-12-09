package es.tracker.modelo;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Guarda el estado de la candidatura en la base de datos como texto en minusculas
 * (por ejemplo "pendiente"), igual que en la v2.0 y en el CSV.
 */
@Converter
public class ConversorEstado implements AttributeConverter<Estado, String> {

    /**
     * Pasa el estado al texto de la columna.
     *
     * @param estado el estado
     * @return el texto que se guarda, o null
     */
    @Override
    public String convertToDatabaseColumn(Estado estado) {
        return estado == null ? null : estado.texto();
    }

    /**
     * Pasa el texto de la columna al estado.
     *
     * @param texto el texto guardado
     * @return el estado, o null
     */
    @Override
    public Estado convertToEntityAttribute(String texto) {
        return texto == null ? null : Estado.desdeTexto(texto);
    }
}
