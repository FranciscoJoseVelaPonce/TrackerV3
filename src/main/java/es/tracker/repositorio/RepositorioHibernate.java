package es.tracker.repositorio;

import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.Optional;

/**
 * Implementacion comun del {@link Repositorio} con Hibernate. Usa
 * getCurrentSession(), la sesion ligada al hilo: con current_session_context_class=thread
 * todas las operaciones necesitan una transaccion activa, y este repositorio no la
 * abre ni la cierra porque eso es trabajo del servicio.
 *
 * @param <T> tipo de entidad
 */
public abstract class RepositorioHibernate<T> implements Repositorio<T, Integer> {

    /** Fabrica de sesiones compartida de la que se obtiene la sesion actual. */
    protected final SessionFactory sessionFactory;
    private final Class<T> tipo;

    /**
     * Crea el repositorio.
     *
     * @param sessionFactory fabrica de sesiones compartida
     * @param tipo           clase de la entidad
     */
    protected RepositorioHibernate(SessionFactory sessionFactory, Class<T> tipo) {
        this.sessionFactory = sessionFactory;
        this.tipo = tipo;
    }

    /**
     * Devuelve la sesion ligada al hilo actual. Hace falta una transaccion activa.
     *
     * @return la sesion actual
     */
    protected Session sesion() {
        return sessionFactory.getCurrentSession();
    }

    /**
     * {@inheritDoc}
     * <p>Usa {@link Session#find(Class, Object)} y envuelve el posible null en un Optional.</p>
     */
    @Override
    public Optional<T> buscarPorId(Integer id) {
        return Optional.ofNullable(sesion().find(tipo, id));
    }

    /**
     * {@inheritDoc}
     * <p>Ejecuta la consulta HQL "FROM" de la entidad.</p>
     */
    @Override
    public List<T> listar() {
        return sesion().createQuery("FROM " + tipo.getSimpleName(), tipo).getResultList();
    }

    /**
     * {@inheritDoc}
     * <p>Hace persist si la entidad es nueva (sin id) y merge si ya existe.</p>
     */
    @Override
    public T guardar(T entidad) {
        if (sessionFactory.getPersistenceUnitUtil().getIdentifier(entidad) == null) {
            sesion().persist(entidad);
            return entidad;
        }
        return sesion().merge(entidad);
    }

    /**
     * {@inheritDoc}
     * <p>Usa {@link Session#remove(Object)}; las relaciones con cascade se borran tambien.</p>
     */
    @Override
    public void borrar(T entidad) {
        sesion().remove(entidad);
    }
}
