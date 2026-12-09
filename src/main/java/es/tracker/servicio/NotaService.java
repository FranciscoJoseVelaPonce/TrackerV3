package es.tracker.servicio;

import es.tracker.modelo.Nota;
import es.tracker.repositorio.RepositorioNotas;
import org.hibernate.SessionFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Servicio de negocio de las notas de las candidaturas: listar, crear, editar y borrar.
 * Valida los datos y abre la transaccion de cada operacion.
 */
public class NotaService {

    private final SessionFactory sf;
    private final RepositorioNotas repositorio;
    private final Clock reloj;

    /**
     * Crea el servicio inyectando sus dependencias.
     *
     * @param sf          fabrica de sesiones compartida
     * @param repositorio repositorio de notas (no gestiona transacciones)
     * @param reloj       reloj para saber que dia es hoy (en los tests se usa uno fijo)
     */
    public NotaService(SessionFactory sf, RepositorioNotas repositorio, Clock reloj) {
        this.sf = sf;
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    /**
     * Devuelve las notas de una candidatura, de la mas reciente a la mas antigua.
     *
     * @param idOferta el id de la candidatura
     * @return las notas de la candidatura
     */
    public List<Nota> deOferta(int idOferta) {
        return Transacciones.ejecutar(sf, () -> repositorio.listarDeOferta(idOferta), "No se han podido leer las notas.");
    }

    /**
     * Guarda una nota nueva.
     *
     * @param nota la nota, sin id
     * @return la nota con su id
     * @throws IllegalArgumentException si tiene id, esta vacia, la candidatura no esta
     *                                  guardada o la fecha es posterior a hoy
     */
    public Nota crear(Nota nota) {
        if (nota.getId() != null) {
            throw new IllegalArgumentException("Una nota nueva no puede tener id.");
        }
        limpiarYValidar(nota);
        return Transacciones.ejecutar(sf, () -> repositorio.guardar(nota), "No se ha podido guardar la nota.");
    }

    /**
     * Guarda los cambios de una nota.
     *
     * @param nota la nota con su id y el texto nuevo
     * @throws IllegalArgumentException si no tiene id o algun dato no es valido
     * @throws NoSuchElementException   si la nota no existe
     */
    public void actualizar(Nota nota) {
        if (nota.getId() == null) {
            throw new IllegalArgumentException("Para editar una nota hace falta su id.");
        }
        limpiarYValidar(nota);
        Transacciones.ejecutarSinResultado(sf, () -> {
            repositorio.buscarPorId(nota.getId()).orElseThrow(() -> noExiste(nota.getId()));
            repositorio.guardar(nota);
        }, "No se ha podido actualizar la nota.");
    }

    /**
     * Borra una nota.
     *
     * @param id el id de la nota
     * @throws NoSuchElementException si no existe
     */
    public void borrar(int id) {
        Transacciones.ejecutarSinResultado(sf,
                () -> repositorio.borrar(repositorio.buscarPorId(id).orElseThrow(() -> noExiste(id))),
                "No se ha podido borrar la nota.");
    }

    private void limpiarYValidar(Nota nota) {
        if (nota.getOferta() == null || nota.getOferta().getId() == null) {
            throw new IllegalArgumentException("Guarda primero la candidatura antes de añadirle notas.");
        }
        nota.setContenido(Validaciones.obligatorio(nota.getContenido(), "La nota no puede estar vacía."));
        Validaciones.obligatorio(nota.getFecha(), "La fecha de la nota es obligatoria.");
        if (nota.getFecha().isAfter(LocalDate.now(reloj))) {
            throw new IllegalArgumentException("La fecha de la nota no puede ser posterior a hoy.");
        }
    }

    private static NoSuchElementException noExiste(int id) {
        return new NoSuchElementException("No existe ninguna nota con el ID " + id + ".");
    }
}
