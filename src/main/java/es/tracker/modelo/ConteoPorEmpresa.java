package es.tracker.modelo;

/**
 * Numero de candidaturas enviadas a una empresa. Lo crea directamente
 * la consulta HQL de estadisticas con SELECT new.
 *
 * @param empresa nombre de la empresa
 * @param total   numero de candidaturas
 */
public record ConteoPorEmpresa(String empresa, Long total) {
}
