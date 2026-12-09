package es.tracker.servicio;

import es.tracker.modelo.Entrevista;
import es.tracker.modelo.Estado;
import es.tracker.modelo.Oferta;
import es.tracker.modelo.ResultadoEntrevista;
import es.tracker.repositorio.RepositorioEntrevistas;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.NoSuchElementException;
import java.util.Optional;

import static es.tracker.Datos.HOY;
import static es.tracker.Datos.empresa;
import static es.tracker.Datos.entrevista;
import static es.tracker.Datos.oferta;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntrevistaServiceTest {

    private static final Oferta OFERTA = oferta(3, "Programador Backend", empresa(1, "Accenture"), Estado.ENTREVISTA, HOY);

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private SessionFactory sf;

    @Mock
    private RepositorioEntrevistas repositorio;

    private EntrevistaService servicio;

    @BeforeEach
    void preparar() {
        servicio = new EntrevistaService(sf, repositorio);
    }

    @Test
    @DisplayName("Crear una entrevista la guarda y devuelve su id")
    void crearGuarda() {
        Entrevista nueva = entrevista(null, OFERTA, ResultadoEntrevista.PENDIENTE);
        when(repositorio.guardar(nueva)).thenReturn(entrevista(5, OFERTA, ResultadoEntrevista.PENDIENTE));

        assertEquals(5, servicio.crear(nueva).getId());
    }

    @Test
    @DisplayName("Una entrevista nueva no puede traer id")
    void crearConId() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(entrevista(2, OFERTA, ResultadoEntrevista.PENDIENTE)));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    @DisplayName("Una entrevista tiene que ser de una candidatura guardada y tener tipo")
    void datosObligatorios() {
        Oferta sinGuardar = oferta(null, "Analista", OFERTA.getEmpresa(), Estado.PENDIENTE, HOY);
        Entrevista sinTipo = entrevista(null, OFERTA, ResultadoEntrevista.PENDIENTE);
        sinTipo.setTipo(null);

        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(entrevista(null, sinGuardar, ResultadoEntrevista.PENDIENTE)));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(sinTipo));
    }

    @Test
    @DisplayName("Editar o borrar una entrevista que no existe da un error claro")
    void entrevistaQueNoExiste() {
        when(repositorio.buscarPorId(9)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> servicio.actualizar(entrevista(9, OFERTA, ResultadoEntrevista.POSITIVO)));
        assertThrows(NoSuchElementException.class, () -> servicio.borrar(9));
    }
}
