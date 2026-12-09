package es.tracker.servicio;

import es.tracker.modelo.Empresa;
import es.tracker.modelo.Estado;
import es.tracker.modelo.FiltroOferta;
import es.tracker.modelo.Nota;
import es.tracker.modelo.Oferta;
import es.tracker.repositorio.FilaCsv;
import es.tracker.repositorio.LectorCsvOfertas;
import es.tracker.repositorio.RepositorioEmpresas;
import es.tracker.repositorio.RepositorioOfertas;
import org.hibernate.SessionFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Servicio de negocio de las candidaturas: buscar, ver, crear, editar, cambiar el
 * estado, borrar e importar el CSV. Valida los datos y abre la transaccion de cada
 * operacion; el acceso a datos lo hacen los repositorios.
 */
public class OfertaService {

    /** Sector que se pone a las empresas que se crean al importar el CSV. */
    public static final String SECTOR_DESCONOCIDO = "Sin especificar";

    private final SessionFactory sf;
    private final RepositorioOfertas repositorio;
    private final RepositorioEmpresas repositorioEmpresas;
    private final LectorCsvOfertas lectorCsv;
    private final Clock reloj;

    /**
     * Crea el servicio inyectando sus dependencias.
     *
     * @param sf                  fabrica de sesiones compartida
     * @param repositorio         repositorio de candidaturas
     * @param repositorioEmpresas repositorio de empresas, para la importacion
     * @param lectorCsv           lector del CSV para importar
     * @param reloj               reloj para saber que dia es hoy (en los tests se usa uno fijo)
     */
    public OfertaService(SessionFactory sf, RepositorioOfertas repositorio, RepositorioEmpresas repositorioEmpresas,
                         LectorCsvOfertas lectorCsv, Clock reloj) {
        this.sf = sf;
        this.repositorio = repositorio;
        this.repositorioEmpresas = repositorioEmpresas;
        this.lectorCsv = lectorCsv;
        this.reloj = reloj;
    }

    /**
     * Busca candidaturas con un filtro.
     *
     * @param filtro los criterios, o null para traerlas todas
     * @return las candidaturas que cumplen el filtro
     */
    public List<Oferta> buscar(FiltroOferta filtro) {
        return Transacciones.ejecutar(sf, () -> repositorio.buscar(filtro == null ? FiltroOferta.TODAS : filtro),
                "No se han podido buscar las candidaturas.");
    }

    /**
     * Devuelve una candidatura con su empresa.
     *
     * @param id el id de la candidatura
     * @return la candidatura
     * @throws NoSuchElementException si no existe
     */
    public Oferta ver(int id) {
        return Transacciones.ejecutar(sf, () -> repositorio.buscarPorId(id).orElseThrow(() -> noExiste(id)),
                "No se ha podido buscar la candidatura " + id + ".");
    }

    /**
     * Da de alta una candidatura.
     *
     * @param oferta la candidatura nueva, sin id
     * @return la candidatura guardada con su id
     * @throws IllegalArgumentException si falta algun dato o alguno no es valido
     */
    public Oferta crear(Oferta oferta) {
        if (oferta.getId() != null) {
            throw new IllegalArgumentException("Una candidatura nueva no puede tener id.");
        }
        limpiarYValidar(oferta);
        return Transacciones.ejecutar(sf, () -> repositorio.guardar(oferta),
                "No se ha podido guardar la candidatura " + oferta.getTitulo() + ".");
    }

    /**
     * Guarda los cambios de una candidatura: la busca en la base de datos y le copia
     * los datos nuevos, sin tocar sus entrevistas ni sus notas.
     *
     * @param oferta la candidatura con su id y los datos nuevos
     * @throws IllegalArgumentException si falta algun dato o alguno no es valido
     * @throws NoSuchElementException   si la candidatura no existe
     */
    public void actualizar(Oferta oferta) {
        if (oferta.getId() == null) {
            throw new IllegalArgumentException("Para editar una candidatura hace falta su id.");
        }
        limpiarYValidar(oferta);
        Transacciones.ejecutarSinResultado(sf, () -> {
            Oferta guardada = repositorio.buscarPorId(oferta.getId()).orElseThrow(() -> noExiste(oferta.getId()));
            guardada.setTitulo(oferta.getTitulo());
            guardada.setEmpresa(repositorioEmpresas.buscarPorId(oferta.getEmpresa().getId())
                    .orElseThrow(() -> new NoSuchElementException("La empresa elegida ya no existe.")));
            guardada.setEstado(oferta.getEstado());
            guardada.setFechaPostulacion(oferta.getFechaPostulacion());
            guardada.setEnlace(oferta.getEnlace());
            guardada.setDescripcion(oferta.getDescripcion());
            guardada.setSalario(oferta.getSalario());
        }, "No se ha podido actualizar la candidatura " + oferta.getTitulo() + ".");
    }

    /**
     * Cambia el estado de una candidatura.
     *
     * @param id     el id de la candidatura
     * @param estado el estado nuevo
     * @throws IllegalArgumentException si el estado es null
     * @throws NoSuchElementException   si la candidatura no existe
     */
    public void cambiarEstado(int id, Estado estado) {
        Validaciones.obligatorio(estado, "Elige un estado.");
        boolean cambiada = Transacciones.ejecutar(sf, () -> repositorio.cambiarEstado(id, estado),
                "No se ha podido cambiar el estado de la candidatura " + id + ".");
        if (!cambiada) {
            throw noExiste(id);
        }
    }

    /**
     * Borra una candidatura con sus entrevistas y sus notas (cascade de las relaciones).
     *
     * @param id el id de la candidatura
     * @throws NoSuchElementException si no existe
     */
    public void borrar(int id) {
        Transacciones.ejecutarSinResultado(sf,
                () -> repositorio.borrar(repositorio.buscarPorId(id).orElseThrow(() -> noExiste(id))),
                "No se ha podido borrar la candidatura. No se ha cambiado nada.");
    }

    /**
     * Importa las candidaturas de un CSV de la v1.0 en una sola transaccion. Las empresas
     * que no existen se crean con el sector "Sin especificar" y las notas del CSV se
     * guardan como una {@link Nota}. Si algo falla no se guarda nada.
     *
     * @param ruta el archivo CSV
     * @return cuantas se han importado, cuantas empresas se han creado y que lineas no valian
     * @throws IOException si no se puede leer el archivo
     */
    public ResultadoImportacion importar(Path ruta) throws IOException {
        LectorCsvOfertas.Lectura lectura = lectorCsv.leer(ruta);
        if (lectura.filas().isEmpty()) {
            return new ResultadoImportacion(0, 0, lectura.lineasNoValidas());
        }
        LocalDate hoy = LocalDate.now(reloj);
        int empresasCreadas = Transacciones.ejecutar(sf, () -> guardarFilas(lectura.filas(), hoy),
                "No se ha podido importar el CSV. No se ha guardado ninguna candidatura.");
        return new ResultadoImportacion(lectura.filas().size(), empresasCreadas, lectura.lineasNoValidas());
    }

    private int guardarFilas(List<FilaCsv> filas, LocalDate hoy) {
        Map<String, Empresa> empresas = new HashMap<>();
        int creadas = 0;
        for (FilaCsv fila : filas) {
            String clave = fila.nombreEmpresa().toLowerCase(Locale.ROOT);
            Empresa empresa = empresas.get(clave);
            if (empresa == null) {
                empresa = repositorioEmpresas.buscarPorNombre(fila.nombreEmpresa()).orElse(null);
                if (empresa == null) {
                    empresa = new Empresa();
                    empresa.setNombre(fila.nombreEmpresa());
                    empresa.setSector(SECTOR_DESCONOCIDO);
                    empresa.setFechaRegistro(hoy);
                    repositorioEmpresas.guardar(empresa);
                    creadas++;
                }
                empresas.put(clave, empresa);
            }
            Oferta oferta = new Oferta();
            oferta.setTitulo(fila.titulo());
            oferta.setEmpresa(empresa);
            oferta.setEstado(fila.estado());
            oferta.setFechaPostulacion(fila.fechaPostulacion());
            oferta.setEnlace(Validaciones.opcional(fila.enlace()));
            if (!fila.notas().isEmpty()) {
                Nota nota = new Nota();
                nota.setContenido(fila.notas());
                nota.setFecha(fila.fechaPostulacion());
                oferta.addNota(nota);
            }
            repositorio.guardar(oferta);
        }
        return creadas;
    }

    private void limpiarYValidar(Oferta oferta) {
        oferta.setTitulo(Validaciones.obligatorio(oferta.getTitulo(), "El título no puede estar vacío."));
        Validaciones.obligatorio(oferta.getEmpresa(), "La empresa es obligatoria.");
        Validaciones.obligatorio(oferta.getEstado(),
                "El estado es obligatorio. Estados permitidos: " + Estado.textosPermitidos());
        Validaciones.obligatorio(oferta.getFechaPostulacion(), "La fecha de postulación es obligatoria.");
        if (oferta.getEmpresa().getId() == null) {
            throw new IllegalArgumentException("Guarda primero la empresa antes de usarla en una candidatura.");
        }
        if (oferta.getFechaPostulacion().isAfter(LocalDate.now(reloj))) {
            throw new IllegalArgumentException("La fecha de postulación no puede ser posterior a hoy.");
        }
        if (oferta.getSalario() != null && oferta.getSalario() < 0) {
            throw new IllegalArgumentException("El salario no puede ser negativo.");
        }
        oferta.setEnlace(Validaciones.opcional(oferta.getEnlace()));
        oferta.setDescripcion(Validaciones.opcional(oferta.getDescripcion()));
        Validaciones.comprobarUrl(oferta.getEnlace(), "El enlace de la oferta");
    }

    private static NoSuchElementException noExiste(int id) {
        return new NoSuchElementException("No existe ninguna candidatura con el ID " + id + ".");
    }

    /**
     * Lo que devuelve la importacion.
     *
     * @param importadas      numero de candidaturas que se han guardado
     * @param empresasCreadas numero de empresas nuevas que se han creado
     * @param lineasNoValidas lineas del CSV que no se han podido leer
     */
    public record ResultadoImportacion(int importadas, int empresasCreadas, List<Integer> lineasNoValidas) {
    }
}
