package es.tracker.repositorio;

import es.tracker.modelo.Empresa;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Repositorio de {@link Empresa} sobre Hibernate con consultas HQL.
 * Necesita una transaccion activa abierta por el servicio.
 */
public class RepositorioEmpresas extends RepositorioHibernate<Empresa> {

    /**
     * Crea el repositorio.
     *
     * @param sessionFactory fabrica de sesiones compartida
     */
    public RepositorioEmpresas(SessionFactory sessionFactory) {
        super(sessionFactory, Empresa.class);
    }

    /**
     * {@inheritDoc}
     * <p>Ordenadas por nombre.</p>
     */
    @Override
    public List<Empresa> listar() {
        return sesion().createQuery("FROM Empresa e ORDER BY e.nombre", Empresa.class).getResultList();
    }

    /**
     * Busca una empresa por su nombre sin distinguir mayusculas y minusculas.
     *
     * @param nombre nombre a buscar
     * @return la empresa, o vacio si no existe
     */
    public Optional<Empresa> buscarPorNombre(String nombre) {
        return sesion().createQuery("FROM Empresa e WHERE LOWER(e.nombre) = LOWER(:nombre)", Empresa.class)
                .setParameter("nombre", nombre.strip())
                .uniqueResultOptional();
    }

    /**
     * Cuenta las candidaturas de cada empresa con una consulta HQL agrupada.
     * Las empresas sin candidaturas no aparecen.
     *
     * @return el numero de candidaturas por id de empresa
     */
    public Map<Integer, Long> contarOfertasPorEmpresa() {
        return sesion().createQuery("SELECT o.empresa.id, COUNT(o) FROM Oferta o GROUP BY o.empresa.id", Object[].class)
                .getResultList()
                .stream()
                .collect(Collectors.toMap(fila -> (Integer) fila[0], fila -> (Long) fila[1]));
    }
}
