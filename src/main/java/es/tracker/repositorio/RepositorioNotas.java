package es.tracker.repositorio;

import es.tracker.modelo.Nota;
import org.hibernate.SessionFactory;

import java.util.List;

/**
 * Repositorio de {@link Nota} sobre Hibernate con consultas HQL.
 * Necesita una transaccion activa abierta por el servicio.
 */
public class RepositorioNotas extends RepositorioHibernate<Nota> {

    /**
     * Crea el repositorio.
     *
     * @param sessionFactory fabrica de sesiones compartida
     */
    public RepositorioNotas(SessionFactory sessionFactory) {
        super(sessionFactory, Nota.class);
    }

    /**
     * Devuelve las notas de una candidatura, de la mas reciente a la mas antigua.
     *
     * @param idOferta el id de la candidatura
     * @return las notas de esa candidatura
     */
    public List<Nota> listarDeOferta(Integer idOferta) {
        return sesion().createQuery("SELECT n FROM Nota n JOIN FETCH n.oferta o JOIN FETCH o.empresa"
                        + " WHERE o.id = :idOferta ORDER BY n.fecha DESC, n.id DESC", Nota.class)
                .setParameter("idOferta", idOferta)
                .getResultList();
    }
}
