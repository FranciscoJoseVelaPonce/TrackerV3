package es.tracker.servicio;

import es.tracker.modelo.Estado;
import es.tracker.modelo.Nota;
import es.tracker.modelo.Oferta;
import es.tracker.repositorio.RepositorioNotas;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.ZoneId;
import java.util.NoSuchElementException;
import java.util.Optional;

import static es.tracker.Datos.HOY;
import static es.tracker.Datos.empresa;
import static es.tracker.Datos.nota;
import static es.tracker.Datos.oferta;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotaServiceTest {

    private static final Oferta OFERTA = oferta(3, "Programador Backend", empresa(1, "Accenture"), Estado.ENTREVISTA, HOY);

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private SessionFactory sf;

    @Mock
    private RepositorioNotas repositorio;

    private NotaService servicio;

    @BeforeEach
    void preparar() {
        servicio = new NotaService(sf, repositorio,
                Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault()));
    }

    @Test
    @DisplayName("Crear una nota la guarda sin los espacios de los extremos")
    void crearGuarda() {
        Nota nueva = nota(null, OFERTA, "  Llamar a la recruiter  ", HOY);
        when(repositorio.guardar(nueva)).thenReturn(nueva);

        servicio.crear(nueva);

        assertEquals("Llamar a la recruiter", nueva.getContenido());
    }

    @Test
    @DisplayName("Una nota vacía no se puede crear")
    void notaVacia() {
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(nota(null, OFERTA, "   ", HOY)));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    @DisplayName("No se puede añadir una nota a una candidatura sin guardar")
    void candidaturaSinGuardar() {
        Oferta sinGuardar = oferta(null, "Analista", OFERTA.getEmpresa(), Estado.PENDIENTE, HOY);

        assertThrows(IllegalArgumentException.class, () -> servicio.crear(nota(null, sinGuardar, "Hola", HOY)));
    }

    @Test
    @DisplayName("La fecha de una nota no puede ser posterior a hoy")
    void fechaFutura() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(nota(null, OFERTA, "Hola", HOY.plusDays(1))));
    }

    @Test
    @DisplayName("Editar o borrar una nota que no existe da un error claro")
    void notaQueNoExiste() {
        when(repositorio.buscarPorId(8)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> servicio.actualizar(nota(8, OFERTA, "Hola", HOY)));
        assertThrows(NoSuchElementException.class, () -> servicio.borrar(8));
    }
}
