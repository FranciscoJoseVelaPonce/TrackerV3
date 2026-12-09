package es.tracker.repositorio;

import es.tracker.modelo.Estado;
import es.tracker.modelo.FiltroOferta;
import es.tracker.modelo.Oferta;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Repositorio de {@link Oferta} sobre Hibernate con consultas HQL.
 * Necesita una transaccion activa abierta por el servicio.
 */
public class RepositorioOfertas extends RepositorioHibernate<Oferta> {

    /**
     * Crea el repositorio.
     *
     * @param sessionFactory fabrica de sesiones compartida
     */
    public RepositorioOfertas(SessionFactory sessionFactory) {
        super(sessionFactory, Oferta.class);
    }

    /**
     * {@inheritDoc}
     * <p>Con su empresa, de la mas reciente a la mas antigua.</p>
     */
    @Override
    public List<Oferta> listar() {
        return buscar(FiltroOferta.TODAS);
    }

    /**
     * Busca candidaturas que cumplan todos los criterios del filtro. La consulta HQL
     * se monta con trozos fijos y los valores van siempre como parametros con nombre.
     *
     * @param filtro los criterios; los que son null no se usan
     * @return las candidaturas con su empresa, de la mas reciente a la mas antigua
     */
    public List<Oferta> buscar(FiltroOferta filtro) {
        StringBuilder hql = new StringBuilder("SELECT o FROM Oferta o JOIN FETCH o.empresa e WHERE 1 = 1");
        Map<String, Object> parametros = new HashMap<>();
        if (filtro.texto() != null) {
            hql.append(" AND (LOWER(o.titulo) LIKE :texto OR LOWER(e.nombre) LIKE :texto)");
            parametros.put("texto", "%" + filtro.texto().toLowerCase(Locale.ROOT) + "%");
        }
        if (filtro.estado() != null) {
            hql.append(" AND o.estado = :estado");
            parametros.put("estado", filtro.estado());
        }
        if (filtro.idEmpresa() != null) {
            hql.append(" AND e.id = :idEmpresa");
            parametros.put("idEmpresa", filtro.idEmpresa());
        }
        if (filtro.salarioMin() != null) {
            hql.append(" AND o.salario >= :salarioMin");
            parametros.put("salarioMin", filtro.salarioMin());
        }
        if (filtro.salarioMax() != null) {
            hql.append(" AND o.salario <= :salarioMax");
            parametros.put("salarioMax", filtro.salarioMax());
        }
        if (filtro.desde() != null) {
            hql.append(" AND o.fechaPostulacion >= :desde");
            parametros.put("desde", filtro.desde());
        }
        if (filtro.hasta() != null) {
            hql.append(" AND o.fechaPostulacion <= :hasta");
            parametros.put("hasta", filtro.hasta());
        }
        hql.append(" ORDER BY o.fechaPostulacion DESC, o.id DESC");

        Query<Oferta> consulta = sesion().createQuery(hql.toString(), Oferta.class);
        parametros.forEach(consulta::setParameter);
        return consulta.getResultList();
    }

    /**
     * Cambia el estado de una candidatura con una consulta UPDATE de HQL.
     *
     * @param id     el id de la candidatura
     * @param estado el estado nuevo
     * @return true si se ha cambiado, false si no existia
     */
    public boolean cambiarEstado(Integer id, Estado estado) {
        return sesion().createMutationQuery("UPDATE Oferta o SET o.estado = :estado WHERE o.id = :id")
                .setParameter("estado", estado)
                .setParameter("id", id)
                .executeUpdate() == 1;
    }
}
