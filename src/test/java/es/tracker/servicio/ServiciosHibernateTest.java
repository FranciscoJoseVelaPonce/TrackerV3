package es.tracker.servicio;

import es.tracker.config.ConfiguracionBD;
import es.tracker.config.FabricaSesiones;
import es.tracker.modelo.ConteoPorEmpresa;
import es.tracker.modelo.ConteoPorEstado;
import es.tracker.modelo.ConteoPorMes;
import es.tracker.modelo.Contacto;
import es.tracker.modelo.Empresa;
import es.tracker.modelo.Estado;
import es.tracker.modelo.FiltroOferta;
import es.tracker.modelo.Nota;
import es.tracker.modelo.Oferta;
import es.tracker.modelo.ResultadoEntrevista;
import es.tracker.modelo.ResumenEmpresa;
import es.tracker.repositorio.LectorCsvOfertas;
import es.tracker.repositorio.PersistenciaException;
import es.tracker.repositorio.RepositorioContactos;
import es.tracker.repositorio.RepositorioEmpresas;
import es.tracker.repositorio.RepositorioEntrevistas;
import es.tracker.repositorio.RepositorioEstadisticas;
import es.tracker.repositorio.RepositorioNotas;
import es.tracker.repositorio.RepositorioOfertas;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static es.tracker.Datos.HOY;
import static es.tracker.Datos.contacto;
import static es.tracker.Datos.empresa;
import static es.tracker.Datos.entrevista;
import static es.tracker.Datos.nota;
import static es.tracker.Datos.oferta;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba los servicios con los repositorios de Hibernate de verdad, sobre una
 * base de datos H2 en memoria en modo MySQL. Hibernate crea las tablas con create-drop.
 */
class ServiciosHibernateTest {

    private SessionFactory sf;
    private OfertaService ofertas;
    private EmpresaService empresas;
    private EntrevistaService entrevistas;
    private NotaService notas;
    private ContactoService contactos;
    private EstadisticasService estadisticas;
    private Empresa indra;
    private Empresa accenture;

    @BeforeEach
    void preparar() {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        sf = FabricaSesiones.crear(new ConfiguracionBD(url, "sa", ""), Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        RepositorioEmpresas repositorioEmpresas = new RepositorioEmpresas(sf);
        ofertas = new OfertaService(sf, new RepositorioOfertas(sf), repositorioEmpresas, new LectorCsvOfertas(), reloj);
        empresas = new EmpresaService(sf, repositorioEmpresas);
        entrevistas = new EntrevistaService(sf, new RepositorioEntrevistas(sf));
        notas = new NotaService(sf, new RepositorioNotas(sf), reloj);
        contactos = new ContactoService(sf, new RepositorioContactos(sf), reloj);
        estadisticas = new EstadisticasService(sf, new RepositorioEstadisticas(sf));
        indra = empresas.crear(empresa(null, "Indra"));
        accenture = empresas.crear(empresa(null, "Accenture"));
    }

    @AfterEach
    void cerrar() {
        sf.close();
    }

    private Oferta candidatura(String titulo, Empresa empresa, Estado estado, LocalDate fecha, Double salario) {
        Oferta oferta = oferta(null, titulo, empresa, estado, fecha);
        oferta.setSalario(salario);
        return ofertas.crear(oferta);
    }

    @Test
    @DisplayName("Guardar una candidatura le da id y se puede leer con su empresa")
    void guardarYLeer() {
        Oferta guardada = candidatura("Desarrollador Java", indra, Estado.PENDIENTE, HOY, 24000.0);

        assertNotNull(guardada.getId());
        Oferta leida = ofertas.ver(guardada.getId());
        assertEquals("Desarrollador Java", leida.getTitulo());
        assertEquals("Indra", leida.getEmpresa().getNombre());
        assertEquals(Estado.PENDIENTE, leida.getEstado());
        assertEquals(24000.0, leida.getSalario());
    }

    @Test
    @DisplayName("Los filtros de la consulta HQL se combinan con AND")
    void filtrosCombinados() {
        candidatura("Desarrollador Java", indra, Estado.PENDIENTE, HOY, 24000.0);
        candidatura("Analista Java", accenture, Estado.PENDIENTE, HOY.minusDays(3), 30000.0);
        candidatura("Tester", accenture, Estado.RECHAZADO, HOY, null);

        List<Oferta> encontradas = ofertas.buscar(new FiltroOferta("java", Estado.PENDIENTE, accenture.getId(),
                25000.0, null, null, null));

        assertEquals(1, encontradas.size());
        assertEquals("Analista Java", encontradas.get(0).getTitulo());
        assertEquals(3, ofertas.buscar(null).size());
    }

    @Test
    @DisplayName("Cambiar el estado con una consulta UPDATE de HQL")
    void cambiarEstado() {
        Oferta oferta = candidatura("Desarrollador Java", indra, Estado.PENDIENTE, HOY, null);

        ofertas.cambiarEstado(oferta.getId(), Estado.ACEPTADO);

        assertEquals(Estado.ACEPTADO, ofertas.ver(oferta.getId()).getEstado());
    }

    @Test
    @DisplayName("Editar una candidatura no borra sus notas ni sus entrevistas")
    void editarConservaHijos() {
        Oferta oferta = candidatura("Desarrollador Java", indra, Estado.PENDIENTE, HOY, null);
        notas.crear(nota(null, oferta, "Primera nota", HOY));
        entrevistas.crear(entrevista(null, oferta, ResultadoEntrevista.PENDIENTE));

        Oferta cambios = oferta(oferta.getId(), "Desarrollador Java Senior", accenture, Estado.ENTREVISTA, HOY);
        cambios.setSalario(35000.0);
        ofertas.actualizar(cambios);

        Oferta editada = ofertas.ver(oferta.getId());
        assertEquals("Desarrollador Java Senior", editada.getTitulo());
        assertEquals("Accenture", editada.getEmpresa().getNombre());
        assertEquals(1, notas.deOferta(oferta.getId()).size());
        assertEquals(1, entrevistas.deOferta(oferta.getId()).size());
    }

    @Test
    @DisplayName("Borrar una candidatura borra en cascada sus entrevistas y notas")
    void borrarCandidaturaEnCascada() {
        Oferta oferta = candidatura("Desarrollador Java", indra, Estado.ENTREVISTA, HOY, null);
        notas.crear(nota(null, oferta, "Preparar Spring", HOY));
        entrevistas.crear(entrevista(null, oferta, ResultadoEntrevista.PENDIENTE));

        ofertas.borrar(oferta.getId());

        assertTrue(ofertas.buscar(null).isEmpty());
        assertTrue(notas.deOferta(oferta.getId()).isEmpty());
        assertTrue(entrevistas.listar().isEmpty());
    }

    @Test
    @DisplayName("Borrar una empresa borra sus contactos, candidaturas, entrevistas y notas")
    void borrarEmpresaEnCascada() {
        Oferta oferta = candidatura("Desarrollador Java", indra, Estado.ENTREVISTA, HOY, null);
        notas.crear(nota(null, oferta, "Nota", HOY));
        entrevistas.crear(entrevista(null, oferta, ResultadoEntrevista.PENDIENTE));
        contactos.crear(contacto(null, "Laura Gómez", indra, "laura@indra.es", ""));

        empresas.borrar(indra.getId());

        assertEquals(List.of(accenture), empresas.listar());
        assertTrue(ofertas.buscar(null).isEmpty());
        assertTrue(contactos.listar().isEmpty());
        assertTrue(entrevistas.listar().isEmpty());
    }

    @Test
    @DisplayName("No se pueden guardar dos empresas con el mismo nombre")
    void nombreRepetido() {
        assertThrows(IllegalArgumentException.class, () -> empresas.crear(empresa(null, "indra")));
    }

    @Test
    @DisplayName("Un error de la base de datos llega como PersistenciaException y no se guarda nada")
    void errorDeBaseDeDatos() {
        Oferta sinEmpresaEnBd = oferta(null, "Dev", empresa(999, "Fantasma"), Estado.PENDIENTE, HOY);

        assertThrows(PersistenciaException.class, () -> ofertas.crear(sinEmpresaEnBd));
        assertTrue(ofertas.buscar(null).isEmpty());
    }

    @Test
    @DisplayName("Las empresas salen con su número de candidaturas")
    void empresasConNumeroDeOfertas() {
        candidatura("A", indra, Estado.PENDIENTE, HOY, null);
        candidatura("B", indra, Estado.PENDIENTE, HOY, null);

        List<ResumenEmpresa> resumen = empresas.listarConNumeroDeOfertas();

        assertEquals("Accenture", resumen.get(0).empresa().getNombre());
        assertEquals(0L, resumen.get(0).ofertas());
        assertEquals(2L, resumen.get(1).ofertas());
    }

    @Test
    @DisplayName("CRUD de contactos con su empresa")
    void crudContactos() {
        Contacto laura = contactos.crear(contacto(null, "Laura Gómez", indra, "laura@indra.es", "600 123 456"));
        contactos.crear(contacto(null, "Pedro Ruiz", accenture, "", ""));

        assertEquals(2, contactos.listar().size());
        assertEquals(1, contactos.deEmpresa(indra.getId()).size());

        Contacto cambios = contacto(laura.getId(), "Laura Gómez Pérez", accenture, "laura@indra.es", "");
        cambios.setPuesto("Tech Lead");
        contactos.actualizar(cambios);
        assertEquals(2, contactos.deEmpresa(accenture.getId()).size());

        contactos.borrar(laura.getId());
        assertEquals(1, contactos.listar().size());
    }

    @Test
    @DisplayName("CRUD de notas de una candidatura")
    void crudNotas() {
        Oferta oferta = candidatura("Desarrollador Java", indra, Estado.PENDIENTE, HOY, null);
        Nota antigua = notas.crear(nota(null, oferta, "Antigua", HOY.minusDays(2)));
        notas.crear(nota(null, oferta, "Reciente", HOY));

        assertEquals("Reciente", notas.deOferta(oferta.getId()).get(0).getContenido());

        notas.actualizar(nota(antigua.getId(), oferta, "Editada", antigua.getFecha()));
        assertEquals("Editada", notas.deOferta(oferta.getId()).get(1).getContenido());

        notas.borrar(antigua.getId());
        assertEquals(1, notas.deOferta(oferta.getId()).size());
    }

    @Test
    @DisplayName("La importación crea empresas nuevas y guarda las notas del CSV como Nota")
    void importar(@TempDir Path carpeta) throws IOException {
        Path csv = carpeta.resolve("candidaturas.csv");
        Files.writeString(csv, """
                id;titulo;empresa;estado;fechaPostulacion;enlace;notas
                1;Backend;Indra;pendiente;01/12/2026;;Me la pasó un amigo
                2;Frontend;Sopra Steria;entrevista;02/12/2026;https://sopra.es/empleo;
                3;Mal;Indra;inventado;02/12/2026;;
                """, StandardCharsets.UTF_8);

        OfertaService.ResultadoImportacion resultado = ofertas.importar(csv);

        assertEquals(2, resultado.importadas());
        assertEquals(1, resultado.empresasCreadas());
        assertEquals(List.of(4), resultado.lineasNoValidas());
        Oferta backend = ofertas.buscar(new FiltroOferta("Backend", null, null, null, null, null, null)).get(0);
        assertEquals("Me la pasó un amigo", notas.deOferta(backend.getId()).get(0).getContenido());
    }

    @Test
    @DisplayName("Estadísticas con HQL: por empresa, por estado y por mes")
    void estadisticas() {
        candidatura("A", indra, Estado.ACEPTADO, LocalDate.of(2026, 10, 5), null);
        candidatura("B", indra, Estado.PENDIENTE, LocalDate.of(2026, 11, 20), null);
        candidatura("C", accenture, Estado.PENDIENTE, LocalDate.of(2026, 11, 21), null);
        candidatura("D", accenture, Estado.RECHAZADO, LocalDate.of(2026, 11, 22), null);

        List<ConteoPorEmpresa> porEmpresa = estadisticas.ofertasPorEmpresa();
        assertEquals(List.of(new ConteoPorEmpresa("Accenture", 2L), new ConteoPorEmpresa("Indra", 2L)), porEmpresa);

        assertEquals(new ConteoPorEstado(Estado.PENDIENTE, 2, 50.0), estadisticas.ofertasPorEstado().get(0));
        assertEquals(25.0, estadisticas.porcentajeExito());

        assertEquals(List.of(new ConteoPorMes(YearMonth.of(2026, 10), 1), new ConteoPorMes(YearMonth.of(2026, 11), 3)),
                estadisticas.ofertasPorMes());
    }
}
