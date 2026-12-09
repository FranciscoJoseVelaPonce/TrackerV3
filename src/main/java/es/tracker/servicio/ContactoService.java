package es.tracker.servicio;

import es.tracker.modelo.Contacto;
import es.tracker.repositorio.RepositorioContactos;
import org.hibernate.SessionFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Servicio de negocio de los contactos: listar, crear, editar y borrar, con las
 * validaciones del correo, el telefono y la fecha. Abre la transaccion de cada operacion.
 */
public class ContactoService {

    private final SessionFactory sf;
    private final RepositorioContactos repositorio;
    private final Clock reloj;

    /**
     * Crea el servicio inyectando sus dependencias.
     *
     * @param sf          fabrica de sesiones compartida
     * @param repositorio repositorio de contactos (no gestiona transacciones)
     * @param reloj       reloj para saber que dia es hoy (en los tests se usa uno fijo)
     */
    public ContactoService(SessionFactory sf, RepositorioContactos repositorio, Clock reloj) {
        this.sf = sf;
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    /**
     * Devuelve todos los contactos con su empresa, ordenados por nombre.
     *
     * @return la lista de contactos
     */
    public List<Contacto> listar() {
        return Transacciones.ejecutar(sf, repositorio::listar, "No se han podido leer los contactos.");
    }

    /**
     * Devuelve los contactos que trabajan en una empresa.
     *
     * @param idEmpresa el id de la empresa
     * @return los contactos de esa empresa
     */
    public List<Contacto> deEmpresa(int idEmpresa) {
        return Transacciones.ejecutar(sf, () -> repositorio.listarDeEmpresa(idEmpresa),
                "No se han podido leer los contactos de la empresa.");
    }

    /**
     * Guarda un contacto nuevo.
     *
     * @param contacto el contacto, sin id
     * @return el contacto con su id
     * @throws IllegalArgumentException si tiene id o algun dato no es valido
     */
    public Contacto crear(Contacto contacto) {
        if (contacto.getId() != null) {
            throw new IllegalArgumentException("Un contacto nuevo no puede tener id.");
        }
        limpiarYValidar(contacto);
        return Transacciones.ejecutar(sf, () -> repositorio.guardar(contacto),
                "No se ha podido guardar el contacto " + contacto.getNombre() + ".");
    }

    /**
     * Guarda los cambios de un contacto.
     *
     * @param contacto el contacto con su id y los datos nuevos
     * @throws IllegalArgumentException si no tiene id o algun dato no es valido
     * @throws NoSuchElementException   si el contacto no existe
     */
    public void actualizar(Contacto contacto) {
        if (contacto.getId() == null) {
            throw new IllegalArgumentException("Para editar un contacto hace falta su id.");
        }
        limpiarYValidar(contacto);
        Transacciones.ejecutarSinResultado(sf, () -> {
            repositorio.buscarPorId(contacto.getId()).orElseThrow(() -> noExiste(contacto.getId()));
            repositorio.guardar(contacto);
        }, "No se ha podido actualizar el contacto " + contacto.getNombre() + ".");
    }

    /**
     * Borra un contacto.
     *
     * @param id el id del contacto
     * @throws NoSuchElementException si no existe
     */
    public void borrar(int id) {
        Transacciones.ejecutarSinResultado(sf,
                () -> repositorio.borrar(repositorio.buscarPorId(id).orElseThrow(() -> noExiste(id))),
                "No se ha podido borrar el contacto.");
    }

    private void limpiarYValidar(Contacto contacto) {
        contacto.setNombre(Validaciones.obligatorio(contacto.getNombre(), "El nombre del contacto no puede estar vacío."));
        Validaciones.obligatorio(contacto.getEmpresa(), "La empresa del contacto es obligatoria.");
        if (contacto.getEmpresa().getId() == null) {
            throw new IllegalArgumentException("Guarda primero la empresa antes de usarla en un contacto.");
        }
        Validaciones.obligatorio(contacto.getFechaContacto(), "La fecha de contacto es obligatoria.");
        if (contacto.getFechaContacto().isAfter(LocalDate.now(reloj))) {
            throw new IllegalArgumentException("La fecha de contacto no puede ser posterior a hoy.");
        }
        contacto.setEmail(Validaciones.opcional(contacto.getEmail()));
        contacto.setTelefono(Validaciones.opcional(contacto.getTelefono()));
        contacto.setPuesto(Validaciones.opcional(contacto.getPuesto()));
        contacto.setNotas(Validaciones.opcional(contacto.getNotas()));
        Validaciones.comprobarEmail(contacto.getEmail());
        Validaciones.comprobarTelefono(contacto.getTelefono());
    }

    private static NoSuchElementException noExiste(int id) {
        return new NoSuchElementException("No existe ningún contacto con el ID " + id + ".");
    }
}
