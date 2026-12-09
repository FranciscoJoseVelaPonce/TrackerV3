package es.tracker.servicio;

import es.tracker.modelo.Entrevista;
import es.tracker.repositorio.RepositorioEntrevistas;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * Servicio de negocio de las entrevistas: listar todas o las de una candidatura,
 * crear, editar y borrar. Valida los datos y abre la transaccion de cada operacion.
 */
public class EntrevistaService {

    private final SessionFactory sf;
    private final RepositorioEntrevistas repositorio;

    /**
     * Crea el servicio inyectando sus dependencias.
     *
     * @param sf          fabrica de sesiones compartida
     * @param repositorio repositorio de entrevistas (no gestiona transacciones)
     */
    public EntrevistaService(SessionFactory sf, RepositorioEntrevistas repositorio) {
        this.sf = sf;
        this.repositorio = repositorio;
    }

    /**
     * Devuelve todas las entrevistas con su candidatura y empresa.
     *
     * @return las entrevistas, de la mas reciente a la mas antigua
     */
    public List<Entrevista> listar() {
        return Transacciones.ejecutar(sf, repositorio::listar, "No se han podido leer las entrevistas.");
    }

    /**
     * Devuelve las entrevistas de una candidatura.
     *
     * @param idOferta el id de la candidatura
     * @return las entrevistas ordenadas por fecha
     */
    public List<Entrevista> deOferta(int idOferta) {
        return Transacciones.ejecutar(sf, () -> repositorio.listarDeOferta(idOferta),
                "No se han podido leer las entrevistas.");
    }

    /**
     * Guarda una entrevista nueva.
     *
     * @param entrevista la entrevista, sin id
     * @return la entrevista con su id
     * @throws IllegalArgumentException si tiene id o falta algun dato
     */
    public Entrevista crear(Entrevista entrevista) {
        if (entrevista.getId() != null) {
            throw new IllegalArgumentException("Una entrevista nueva no puede tener id.");
        }
        limpiarYValidar(entrevista);
        return Transacciones.ejecutar(sf, () -> repositorio.guardar(entrevista), "No se ha podido guardar la entrevista.");
    }

    /**
     * Guarda los cambios de una entrevista.
     *
     * @param entrevista la entrevista con su id y los datos nuevos
     * @throws IllegalArgumentException si no tiene id o falta algun dato
     * @throws NoSuchElementException   si la entrevista no existe
     */
    public void actualizar(Entrevista entrevista) {
        if (entrevista.getId() == null) {
            throw new IllegalArgumentException("Para editar una entrevista hace falta su id.");
        }
        limpiarYValidar(entrevista);
        Transacciones.ejecutarSinResultado(sf, () -> {
            repositorio.buscarPorId(entrevista.getId()).orElseThrow(() -> noExiste(entrevista.getId()));
            repositorio.guardar(entrevista);
        }, "No se ha podido actualizar la entrevista.");
    }

    /**
     * Borra una entrevista.
     *
     * @param id el id de la entrevista
     * @throws NoSuchElementException si no existe
     */
    public void borrar(int id) {
        Transacciones.ejecutarSinResultado(sf,
                () -> repositorio.borrar(repositorio.buscarPorId(id).orElseThrow(() -> noExiste(id))),
                "No se ha podido borrar la entrevista.");
    }

    private static void limpiarYValidar(Entrevista entrevista) {
        if (entrevista.getOferta() == null || entrevista.getOferta().getId() == null) {
            throw new IllegalArgumentException("La entrevista tiene que pertenecer a una candidatura guardada.");
        }
        Validaciones.obligatorio(entrevista.getFecha(), "La fecha de la entrevista es obligatoria.");
        Validaciones.obligatorio(entrevista.getTipo(), "El tipo de entrevista es obligatorio.");
        Validaciones.obligatorio(entrevista.getResultado(), "El resultado de la entrevista es obligatorio.");
        entrevista.setNotas(Validaciones.opcional(entrevista.getNotas()));
    }

    private static NoSuchElementException noExiste(int id) {
        return new NoSuchElementException("No existe ninguna entrevista con el ID " + id + ".");
    }
}
