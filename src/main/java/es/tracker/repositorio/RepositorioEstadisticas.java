package es.tracker.repositorio;

import es.tracker.modelo.ConteoPorEmpresa;
import es.tracker.modelo.ConteoPorMes;
import es.tracker.modelo.Estado;
import org.hibernate.SessionFactory;

import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Consultas HQL de agrupacion (GROUP BY y COUNT) para las estadisticas, asi es la
 * base de datos la que hace las cuentas. Necesita una transaccion activa abierta por el servicio.
 */
public class RepositorioEstadisticas {

    private final SessionFactory sessionFactory;

    /**
     * Crea el repositorio.
     *
     * @param sessionFactory fabrica de sesiones compartida
     */
    public RepositorioEstadisticas(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    /**
     * Cuenta las candidaturas de cada empresa, de la que mas tiene a la que menos.
     *
     * @return una fila por empresa con su numero de candidaturas
     */
    public List<ConteoPorEmpresa> ofertasPorEmpresa() {
        return sessionFactory.getCurrentSession().createQuery("""
                        SELECT new es.tracker.modelo.ConteoPorEmpresa(e.nombre, COUNT(o))
                        FROM Oferta o JOIN o.empresa e
                        GROUP BY e.nombre
                        ORDER BY COUNT(o) DESC, e.nombre""", ConteoPorEmpresa.class)
                .getResultList();
    }

    /**
     * Cuenta las candidaturas que hay en cada estado. Los estados sin candidaturas no aparecen.
     *
     * @return el numero de candidaturas de cada estado
     */
    public Map<Estado, Long> ofertasPorEstado() {
        Map<Estado, Long> conteo = new EnumMap<>(Estado.class);
        sessionFactory.getCurrentSession()
                .createQuery("SELECT o.estado, COUNT(o) FROM Oferta o GROUP BY o.estado", Object[].class)
                .getResultList()
                .forEach(fila -> conteo.put((Estado) fila[0], (Long) fila[1]));
        return conteo;
    }

    /**
     * Cuenta las candidaturas enviadas cada mes, del mas antiguo al mas reciente.
     *
     * @return una fila por mes con su numero de candidaturas
     */
    public List<ConteoPorMes> ofertasPorMes() {
        return sessionFactory.getCurrentSession().createQuery("""
                        SELECT YEAR(o.fechaPostulacion), MONTH(o.fechaPostulacion), COUNT(o)
                        FROM Oferta o
                        GROUP BY YEAR(o.fechaPostulacion), MONTH(o.fechaPostulacion)
                        ORDER BY YEAR(o.fechaPostulacion), MONTH(o.fechaPostulacion)""", Object[].class)
                .getResultList()
                .stream()
                .map(fila -> new ConteoPorMes(
                        YearMonth.of(((Number) fila[0]).intValue(), ((Number) fila[1]).intValue()),
                        ((Number) fila[2]).longValue()))
                .toList();
    }
}
