package es.tracker.modelo;

import java.time.YearMonth;

/**
 * Numero de candidaturas enviadas en un mes.
 *
 * @param mes   el mes y el año
 * @param total numero de candidaturas enviadas ese mes
 */
public record ConteoPorMes(YearMonth mes, long total) {
}
