package es.tracker;

import es.tracker.modelo.Contacto;
import es.tracker.modelo.Empresa;
import es.tracker.modelo.Entrevista;
import es.tracker.modelo.Estado;
import es.tracker.modelo.Nota;
import es.tracker.modelo.Oferta;
import es.tracker.modelo.ResultadoEntrevista;
import es.tracker.modelo.TipoEntrevista;

import java.time.LocalDate;

/**
 * Crea objetos de prueba para los tests, para no repetir los setters en cada test.
 */
public final class Datos {

    /** Dia que se usa como "hoy" en todos los tests. */
    public static final LocalDate HOY = LocalDate.of(2026, 12, 9);

    private Datos() {
    }

    /**
     * Crea una empresa del sector Tecnología registrada hoy.
     *
     * @param id     el id, o null si no esta guardada
     * @param nombre el nombre
     * @return la empresa
     */
    public static Empresa empresa(Integer id, String nombre) {
        Empresa empresa = new Empresa();
        empresa.setId(id);
        empresa.setNombre(nombre);
        empresa.setSector("Tecnología");
        empresa.setFechaRegistro(HOY);
        return empresa;
    }

    /**
     * Crea una candidatura pendiente sin enlace ni salario.
     *
     * @param id      el id, o null si no esta guardada
     * @param titulo  el puesto
     * @param empresa la empresa
     * @param estado  el estado
     * @param fecha   la fecha de postulacion
     * @return la candidatura
     */
    public static Oferta oferta(Integer id, String titulo, Empresa empresa, Estado estado, LocalDate fecha) {
        Oferta oferta = new Oferta();
        oferta.setId(id);
        oferta.setTitulo(titulo);
        oferta.setEmpresa(empresa);
        oferta.setEstado(estado);
        oferta.setFechaPostulacion(fecha);
        return oferta;
    }

    /**
     * Crea una entrevista tecnica.
     *
     * @param id        el id, o null si no esta guardada
     * @param oferta    la candidatura
     * @param resultado el resultado
     * @return la entrevista
     */
    public static Entrevista entrevista(Integer id, Oferta oferta, ResultadoEntrevista resultado) {
        Entrevista entrevista = new Entrevista();
        entrevista.setId(id);
        entrevista.setOferta(oferta);
        entrevista.setFecha(HOY);
        entrevista.setTipo(TipoEntrevista.TECNICA);
        entrevista.setResultado(resultado);
        return entrevista;
    }

    /**
     * Crea una nota.
     *
     * @param id        el id, o null si no esta guardada
     * @param oferta    la candidatura
     * @param contenido el texto
     * @param fecha     el dia
     * @return la nota
     */
    public static Nota nota(Integer id, Oferta oferta, String contenido, LocalDate fecha) {
        Nota nota = new Nota();
        nota.setId(id);
        nota.setOferta(oferta);
        nota.setContenido(contenido);
        nota.setFecha(fecha);
        return nota;
    }

    /**
     * Crea un contacto con fecha de contacto de hoy.
     *
     * @param id       el id, o null si no esta guardado
     * @param nombre   el nombre
     * @param empresa  la empresa
     * @param email    el correo
     * @param telefono el telefono
     * @return el contacto
     */
    public static Contacto contacto(Integer id, String nombre, Empresa empresa, String email, String telefono) {
        Contacto contacto = new Contacto();
        contacto.setId(id);
        contacto.setNombre(nombre);
        contacto.setEmpresa(empresa);
        contacto.setEmail(email);
        contacto.setTelefono(telefono);
        contacto.setFechaContacto(HOY);
        return contacto;
    }
}
