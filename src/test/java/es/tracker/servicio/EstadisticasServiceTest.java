package es.tracker.servicio;

import es.tracker.modelo.ConteoPorEstado;
import es.tracker.modelo.Estado;
import es.tracker.repositorio.RepositorioEstadisticas;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstadisticasServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private SessionFactory sf;

    @Mock
    private RepositorioEstadisticas repositorio;

    private EstadisticasService servicio;

    @BeforeEach
    void preparar() {
        servicio = new EstadisticasService(sf, repositorio);
    }

    @Test
    @DisplayName("Salen todos los estados con su porcentaje sobre el total")
    void porcentajePorEstado() {
        when(repositorio.ofertasPorEstado()).thenReturn(Map.of(Estado.PENDIENTE, 6L, Estado.ACEPTADO, 2L));

        List<ConteoPorEstado> filas = servicio.ofertasPorEstado();

        assertEquals(4, filas.size());
        assertEquals(new ConteoPorEstado(Estado.PENDIENTE, 6, 75.0), filas.get(0));
        assertEquals(new ConteoPorEstado(Estado.ENTREVISTA, 0, 0.0), filas.get(1));
        assertEquals(new ConteoPorEstado(Estado.ACEPTADO, 2, 25.0), filas.get(3));
    }

    @Test
    @DisplayName("El porcentaje de éxito es aceptadas entre totales")
    void porcentajeExito() {
        when(repositorio.ofertasPorEstado()).thenReturn(Map.of(Estado.RECHAZADO, 3L, Estado.ACEPTADO, 1L));

        assertEquals(25.0, servicio.porcentajeExito());
    }

    @Test
    @DisplayName("Sin candidaturas el porcentaje de éxito es 0 y no se divide por cero")
    void sinCandidaturas() {
        when(repositorio.ofertasPorEstado()).thenReturn(Map.of());

        assertEquals(0.0, servicio.porcentajeExito());
    }
}
