package es.tracker.repositorio;

import es.tracker.modelo.Contacto;
import org.hibernate.SessionFactory;

import java.util.List;

/**
 * Repositorio de {@link Contacto} sobre Hibernate con consultas HQL.
 * Necesita una transaccion activa abierta por el servicio.
 */
public class RepositorioContactos extends RepositorioHibernate<Contacto> {

    private static final String SELECT_CONTACTO = "SELECT c FROM Contacto c JOIN FETCH c.empresa e";

    /**
     * Crea el repositorio.
     *
     * @param sessionFactory fabrica de sesiones compartida
     */
    public RepositorioContactos(SessionFactory sessionFactory) {
        super(sessionFactory, Contacto.class);
    }

    /**
     * {@inheritDoc}
     * <p>Con su empresa, ordenados por nombre.</p>
     */
    @Override
    public List<Contacto> listar() {
        return sesion().createQuery(SELECT_CONTACTO + " ORDER BY c.nombre", Contacto.class).getResultList();
    }

    /**
     * Devuelve los contactos que trabajan en una empresa.
     *
     * @param idEmpresa el id de la empresa
     * @return los contactos de esa empresa ordenados por nombre
     */
    public List<Contacto> listarDeEmpresa(Integer idEmpresa) {
        return sesion().createQuery(SELECT_CONTACTO + " WHERE e.id = :idEmpresa ORDER BY c.nombre", Contacto.class)
                .setParameter("idEmpresa", idEmpresa)
                .getResultList();
    }
}
