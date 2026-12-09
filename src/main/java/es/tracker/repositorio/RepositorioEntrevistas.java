package es.tracker.repositorio;

import es.tracker.modelo.Entrevista;
import org.hibernate.SessionFactory;

import java.util.List;

/**
 * Repositorio de {@link Entrevista} sobre Hibernate con consultas HQL. Las consultas
 * traen ya la candidatura y su empresa con JOIN FETCH, porque la interfaz las enseña
 * despues de cerrar la sesion. Necesita una transaccion activa abierta por el servicio.
 */
public class RepositorioEntrevistas extends RepositorioHibernate<Entrevista> {

    private static final String SELECT_ENTREVISTA =
            "SELECT en FROM Entrevista en JOIN FETCH en.oferta o JOIN FETCH o.empresa";

    /**
     * Crea el repositorio.
     *
     * @param sessionFactory fabrica de sesiones compartida
     */
    public RepositorioEntrevistas(SessionFactory sessionFactory) {
        super(sessionFactory, Entrevista.class);
    }

    /**
     * {@inheritDoc}
     * <p>De la mas reciente a la mas antigua.</p>
     */
    @Override
    public List<Entrevista> listar() {
        return sesion().createQuery(SELECT_ENTREVISTA + " ORDER BY en.fecha DESC, en.id DESC", Entrevista.class)
                .getResultList();
    }

    /**
     * Devuelve las entrevistas de una candidatura ordenadas por fecha.
     *
     * @param idOferta el id de la candidatura
     * @return las entrevistas de esa candidatura
     */
    public List<Entrevista> listarDeOferta(Integer idOferta) {
        return sesion().createQuery(SELECT_ENTREVISTA + " WHERE o.id = :idOferta ORDER BY en.fecha, en.id", Entrevista.class)
                .setParameter("idOferta", idOferta)
                .getResultList();
    }
}
