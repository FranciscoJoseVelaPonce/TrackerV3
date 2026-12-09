package es.tracker.ia;

import es.tracker.modelo.Contacto;
import es.tracker.modelo.Empresa;
import es.tracker.modelo.Estado;
import es.tracker.modelo.Oferta;
import es.tracker.modelo.ResultadoEntrevista;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static es.tracker.Datos.HOY;
import static es.tracker.Datos.contacto;
import static es.tracker.Datos.empresa;
import static es.tracker.Datos.entrevista;
import static es.tracker.Datos.nota;
import static es.tracker.Datos.oferta;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeneradorServiceTest {

    private static final Empresa INDRA = empresa(1, "Indra");

    @Mock
    private ProveedorModelo proveedor;

    private GeneradorService generador;
    private Oferta oferta;

    @BeforeEach
    void preparar() {
        generador = new GeneradorService(proveedor);
        oferta = oferta(3, "Desarrollador Java Junior", INDRA, Estado.ENTREVISTA, HOY);
        oferta.setDescripcion("Spring Boot y microservicios");
        oferta.setSalario(24000.0);
    }

    @Test
    @DisplayName("El prompt lleva los datos reales de la candidatura y devuelve lo que dice el modelo")
    void llevaLosDatos() {
        Contacto laura = contacto(1, "Laura Gómez", INDRA, "", "");
        laura.setPuesto("Talent Acquisition");
        when(proveedor.chat(any())).thenReturn("Estimada Laura: ...");

        String carta = generador.generarCartaPresentacion(oferta,
                List.of(entrevista(1, oferta, ResultadoEntrevista.POSITIVO)),
                List.of(nota(1, oferta, "Les interesa que sepa Docker", HOY)),
                List.of(laura));

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(proveedor).chat(prompt.capture());
        assertEquals("Estimada Laura: ...", carta);
        assertTrue(prompt.getValue().contains("Desarrollador Java Junior"));
        assertTrue(prompt.getValue().contains("\"Indra\" (sector Tecnología)"));
        assertTrue(prompt.getValue().contains("Spring Boot y microservicios"));
        assertTrue(prompt.getValue().contains("técnica (positivo)"));
        assertTrue(prompt.getValue().contains("Les interesa que sepa Docker"));
        assertTrue(prompt.getValue().contains("Laura Gómez, Talent Acquisition"));
    }

    @Test
    @DisplayName("Si faltan datos lo dice en vez de inventarlos")
    void sinDatos() {
        Oferta sinDescripcion = oferta(4, "Analista", INDRA, Estado.PENDIENTE, HOY);
        when(proveedor.chat(any())).thenReturn("Carta");

        generador.generarCartaPresentacion(sinDescripcion, List.of(), List.of(), List.of());

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(proveedor).chat(prompt.capture());
        assertTrue(prompt.getValue().contains("Descripción de la oferta: \"no disponible\""));
        assertTrue(prompt.getValue().contains("Entrevistas: ninguna todavía"));
        assertTrue(prompt.getValue().contains("No inventes datos"));
    }

    @Test
    @DisplayName("Si Ollama no responde llega un error con un mensaje claro")
    void ollamaApagado() {
        when(proveedor.chat(any())).thenThrow(new AsistenteIaException("No se ha podido hablar con Ollama", null));

        AsistenteIaException error = assertThrows(AsistenteIaException.class,
                () -> generador.generarCartaPresentacion(oferta, List.of(), List.of(), List.of()));
        assertEquals("No se ha podido hablar con Ollama", error.getMessage());
    }
}
