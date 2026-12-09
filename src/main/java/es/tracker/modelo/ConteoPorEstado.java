package es.tracker.modelo;

/**
 * Numero de candidaturas que hay en un estado y que parte del total suponen.
 *
 * @param estado     el estado
 * @param total      numero de candidaturas en ese estado
 * @param porcentaje porcentaje sobre el total de candidaturas, de 0 a 100
 */
public record ConteoPorEstado(Estado estado, long total, double porcentaje) {
}
