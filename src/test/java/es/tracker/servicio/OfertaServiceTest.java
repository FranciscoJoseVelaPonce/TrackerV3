package es.tracker.servicio;

import es.tracker.modelo.Empresa;
import es.tracker.modelo.Estado;
import es.tracker.modelo.FiltroOferta;
import es.tracker.modelo.Oferta;
import es.tracker.repositorio.LectorCsvOfertas;
import es.tracker.repositorio.RepositorioEmpresas;
import es.tracker.repositorio.RepositorioOfertas;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static es.tracker.Datos.HOY;
import static es.tracker.Datos.empresa;
import static es.tracker.Datos.oferta;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfertaServiceTest {

    private static final Empresa INDRA = empresa(1, "Indra");

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private SessionFactory sf;

    @Mock
    private RepositorioOfertas repositorio;

    @Mock
    private RepositorioEmpresas repositorioEmpresas;

    @Mock
    private LectorCsvOfertas lectorCsv;

    private OfertaService servicio;

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        servicio = new OfertaService(sf, repositorio, repositorioEmpresas, lectorCsv, reloj);
    }

    @Test
    @DisplayName("Buscar sin filtro pide todas las candidaturas al repositorio")
    void buscarSinFiltroUsaElFiltroVacio() {
        when(repositorio.buscar(FiltroOferta.TODAS)).thenReturn(List.of(oferta(1, "Dev", INDRA, Estado.PENDIENTE, HOY)));

        assertEquals(1, servicio.buscar(null).size());
    }

    @Test
    @DisplayName("Un filtro con el salario mínimo mayor que el máximo no se puede crear")
    void filtroConRangoDeSalarioAlReves() {
        assertThrows(IllegalArgumentException.class,
                () -> new FiltroOferta(null, null, null, 30000.0, 20000.0, null, null));
    }

    @Test
    @DisplayName("Crear una candidatura válida la guarda y limpia los campos opcionales vacíos")
    void crearGuardaLaCandidatura() {
        Oferta nueva = oferta(null, "  Desarrollador Java  ", INDRA, Estado.PENDIENTE, HOY);
        nueva.setEnlace("  ");
        when(repositorio.guardar(nueva)).thenReturn(nueva);

        servicio.crear(nueva);

        assertEquals("Desarrollador Java", nueva.getTitulo());
        assertEquals("", nueva.getEnlace());
        verify(repositorio).guardar(nueva);
    }

    @Test
    @DisplayName("No se guarda una candidatura sin título, con fecha futura o con un enlace mal escrito")
    void crearRechazaDatosNoValidos() {
        Oferta conEnlaceMal = oferta(null, "Dev", INDRA, Estado.PENDIENTE, HOY);
        conEnlaceMal.setEnlace("www.sin-protocolo.com");

        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(oferta(null, " ", INDRA, Estado.PENDIENTE, HOY)));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(oferta(null, "Dev", INDRA, Estado.PENDIENTE, HOY.plusDays(1))));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(conEnlaceMal));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    @DisplayName("No se puede crear una candidatura con una empresa que no está guardada")
    void crearConEmpresaSinGuardar() {
        Oferta oferta = oferta(null, "Analista", empresa(null, "Nueva"), Estado.PENDIENTE, HOY);

        assertThrows(IllegalArgumentException.class, () -> servicio.crear(oferta));
    }

    @Test
    @DisplayName("Editar copia los datos nuevos en la candidatura guardada")
    void actualizarCopiaLosDatos() {
        Oferta guardada = oferta(5, "Dev", INDRA, Estado.PENDIENTE, HOY);
        Oferta cambios = oferta(5, "Dev Senior", INDRA, Estado.ENTREVISTA, HOY);
        cambios.setSalario(30000.0);
        when(repositorio.buscarPorId(5)).thenReturn(Optional.of(guardada));
        when(repositorioEmpresas.buscarPorId(1)).thenReturn(Optional.of(INDRA));

        servicio.actualizar(cambios);

        assertEquals("Dev Senior", guardada.getTitulo());
        assertEquals(Estado.ENTREVISTA, guardada.getEstado());
        assertEquals(30000.0, guardada.getSalario());
    }

    @Test
    @DisplayName("Cambiar el estado de una candidatura que no existe da error")
    void cambiarEstadoDeUnaQueNoExiste() {
        when(repositorio.cambiarEstado(99, Estado.ACEPTADO)).thenReturn(false);

        assertThrows(NoSuchElementException.class, () -> servicio.cambiarEstado(99, Estado.ACEPTADO));
    }

    @Test
    @DisplayName("Ver una candidatura que no existe da un error con un mensaje claro")
    void verUnaQueNoExiste() {
        when(repositorio.buscarPorId(13)).thenReturn(Optional.empty());

        NoSuchElementException error = assertThrows(NoSuchElementException.class, () -> servicio.ver(13));
        assertEquals("No existe ninguna candidatura con el ID 13.", error.getMessage());
    }

    @Test
    @DisplayName("Importar un CSV sin filas válidas no toca la base de datos")
    void importarSinFilasValidas() throws Exception {
        Path csv = Path.of("vacio.csv");
        when(lectorCsv.leer(csv)).thenReturn(new LectorCsvOfertas.Lectura(List.of(), List.of(2, 3)));

        OfertaService.ResultadoImportacion resultado = servicio.importar(csv);

        assertEquals(0, resultado.importadas());
        assertEquals(List.of(2, 3), resultado.lineasNoValidas());
        verify(repositorio, never()).guardar(any());
    }
}
