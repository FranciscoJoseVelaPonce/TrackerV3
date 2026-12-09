package es.tracker.servicio;

import es.tracker.modelo.Empresa;
import es.tracker.modelo.ResumenEmpresa;
import es.tracker.repositorio.RepositorioEmpresas;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Servicio de negocio de las empresas: listar, crear, editar y borrar.
 * Valida los datos y abre la transaccion de cada operacion; el acceso a datos
 * lo hace {@link RepositorioEmpresas}.
 */
public class EmpresaService {

    private final SessionFactory sf;
    private final RepositorioEmpresas repositorio;

    /**
     * Crea el servicio inyectando sus dependencias.
     *
     * @param sf          fabrica de sesiones compartida
     * @param repositorio repositorio de empresas (no gestiona transacciones)
     */
    public EmpresaService(SessionFactory sf, RepositorioEmpresas repositorio) {
        this.sf = sf;
        this.repositorio = repositorio;
    }

    /**
     * Devuelve todas las empresas ordenadas por nombre.
     *
     * @return la lista de empresas
     */
    public List<Empresa> listar() {
        return Transacciones.ejecutar(sf, repositorio::listar, "No se han podido leer las empresas.");
    }

    /**
     * Devuelve todas las empresas con el numero de candidaturas de cada una.
     *
     * @return las empresas con su numero de candidaturas
     */
    public List<ResumenEmpresa> listarConNumeroDeOfertas() {
        return Transacciones.ejecutar(sf, () -> {
            Map<Integer, Long> ofertas = repositorio.contarOfertasPorEmpresa();
            return repositorio.listar().stream()
                    .map(empresa -> new ResumenEmpresa(empresa, ofertas.getOrDefault(empresa.getId(), 0L)))
                    .toList();
        }, "No se han podido leer las empresas.");
    }

    /**
     * Da de alta una empresa.
     *
     * @param empresa la empresa nueva, sin id
     * @return la empresa guardada con su id
     * @throws IllegalArgumentException si falta algun dato, la web no es valida o ya
     *                                  existe una empresa con ese nombre
     */
    public Empresa crear(Empresa empresa) {
        if (empresa.getId() != null) {
            throw new IllegalArgumentException("Una empresa nueva no puede tener id.");
        }
        limpiarYValidar(empresa);
        return Transacciones.ejecutar(sf, () -> {
            comprobarNombreLibre(empresa);
            return repositorio.guardar(empresa);
        }, "No se ha podido guardar la empresa " + empresa.getNombre() + ".");
    }

    /**
     * Guarda los cambios de una empresa: la busca en la base de datos y le copia los datos nuevos.
     *
     * @param empresa la empresa con su id y los datos nuevos
     * @throws IllegalArgumentException si falta algun dato o el nombre ya lo usa otra empresa
     * @throws NoSuchElementException   si la empresa no existe
     */
    public void actualizar(Empresa empresa) {
        if (empresa.getId() == null) {
            throw new IllegalArgumentException("Para editar una empresa hace falta su id.");
        }
        limpiarYValidar(empresa);
        Transacciones.ejecutarSinResultado(sf, () -> {
            comprobarNombreLibre(empresa);
            Empresa guardada = repositorio.buscarPorId(empresa.getId()).orElseThrow(() -> noExiste(empresa.getId()));
            guardada.setNombre(empresa.getNombre());
            guardada.setSector(empresa.getSector());
            guardada.setWeb(empresa.getWeb());
            guardada.setFechaRegistro(empresa.getFechaRegistro());
        }, "No se ha podido actualizar la empresa " + empresa.getNombre() + ".");
    }

    /**
     * Borra una empresa con sus contactos, sus candidaturas y las entrevistas y notas
     * de esas candidaturas (cascade de las relaciones).
     *
     * @param id el id de la empresa
     * @throws NoSuchElementException si la empresa no existe
     */
    public void borrar(int id) {
        Transacciones.ejecutarSinResultado(sf,
                () -> repositorio.borrar(repositorio.buscarPorId(id).orElseThrow(() -> noExiste(id))),
                "No se ha podido borrar la empresa. No se ha cambiado nada.");
    }

    private static void limpiarYValidar(Empresa empresa) {
        empresa.setNombre(Validaciones.obligatorio(empresa.getNombre(), "El nombre de la empresa no puede estar vacío."));
        empresa.setSector(Validaciones.obligatorio(empresa.getSector(), "El sector de la empresa no puede estar vacío."));
        Validaciones.obligatorio(empresa.getFechaRegistro(), "La fecha de registro es obligatoria.");
        empresa.setWeb(Validaciones.opcional(empresa.getWeb()));
        Validaciones.comprobarUrl(empresa.getWeb(), "La web");
    }

    private void comprobarNombreLibre(Empresa empresa) {
        repositorio.buscarPorNombre(empresa.getNombre())
                .filter(otra -> !Objects.equals(otra.getId(), empresa.getId()))
                .ifPresent(otra -> {
                    throw new IllegalArgumentException("Ya existe una empresa llamada " + otra.getNombre() + ".");
                });
    }

    private static NoSuchElementException noExiste(int id) {
        return new NoSuchElementException("No existe ninguna empresa con el ID " + id + ".");
    }
}
