package es.tracker.servicio;

import es.tracker.modelo.ConteoPorEmpresa;
import es.tracker.modelo.ConteoPorEstado;
import es.tracker.modelo.ConteoPorMes;
import es.tracker.modelo.Estado;
import es.tracker.repositorio.RepositorioEstadisticas;
import org.hibernate.SessionFactory;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Estadisticas de las candidaturas: cuantas hay por empresa, por estado y por
 * mes, y el porcentaje de exito (aceptadas entre totales).
 */
public class EstadisticasService {

    private final SessionFactory sf;
    private final RepositorioEstadisticas repositorio;

    /**
     * Crea el servicio inyectando sus dependencias.
     *
     * @param sf          fabrica de sesiones compartida
     * @param repositorio de donde se sacan los conteos (no gestiona transacciones)
     */
    public EstadisticasService(SessionFactory sf, RepositorioEstadisticas repositorio) {
        this.sf = sf;
        this.repositorio = repositorio;
    }

    /**
     * Numero de candidaturas de cada empresa, de la que mas tiene a la que menos.
     *
     * @return una fila por empresa
     */
    public List<ConteoPorEmpresa> ofertasPorEmpresa() {
        return Transacciones.ejecutar(sf, repositorio::ofertasPorEmpresa,
                "No se han podido calcular las candidaturas por empresa.");
    }

    /**
     * Numero de candidaturas en cada estado y su porcentaje sobre el total.
     * Salen todos los estados, aunque no tengan candidaturas.
     *
     * @return una fila por estado, en el orden del enum
     */
    public List<ConteoPorEstado> ofertasPorEstado() {
        Map<Estado, Long> conteo = Transacciones.ejecutar(sf, repositorio::ofertasPorEstado,
                "No se han podido calcular las candidaturas por estado.");
        long total = conteo.values().stream().mapToLong(Long::longValue).sum();
        return Arrays.stream(Estado.values())
                .map(estado -> {
                    long enEstado = conteo.getOrDefault(estado, 0L);
                    return new ConteoPorEstado(estado, enEstado, porcentaje(enEstado, total));
                })
                .toList();
    }

    /**
     * Porcentaje de exito: candidaturas aceptadas entre el total de candidaturas.
     *
     * @return el porcentaje de 0 a 100, o 0 si no hay candidaturas
     */
    public double porcentajeExito() {
        return ofertasPorEstado().stream()
                .filter(fila -> fila.estado() == Estado.ACEPTADO)
                .mapToDouble(ConteoPorEstado::porcentaje)
                .findFirst()
                .orElse(0);
    }

    /**
     * Numero de candidaturas enviadas cada mes, del mas antiguo al mas reciente.
     *
     * @return una fila por mes con candidaturas
     */
    public List<ConteoPorMes> ofertasPorMes() {
        return Transacciones.ejecutar(sf, repositorio::ofertasPorMes,
                "No se han podido calcular las candidaturas por mes.");
    }

    private static double porcentaje(long parte, long total) {
        return total == 0 ? 0 : parte * 100.0 / total;
    }
}
