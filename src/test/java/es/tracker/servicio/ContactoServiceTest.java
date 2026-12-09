package es.tracker.servicio;

import es.tracker.modelo.Contacto;
import es.tracker.modelo.Empresa;
import es.tracker.repositorio.RepositorioContactos;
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
import static es.tracker.Datos.contacto;
import static es.tracker.Datos.empresa;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContactoServiceTest {

    private static final Empresa INDRA = empresa(1, "Indra");

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private SessionFactory sf;

    @Mock
    private RepositorioContactos repositorio;

    private ContactoService servicio;

    @BeforeEach
    void preparar() {
        servicio = new ContactoService(sf, repositorio,
                Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault()));
    }

    @Test
    @DisplayName("Crear un contacto válido lo guarda")
    void crearGuarda() {
        Contacto nuevo = contacto(null, "Laura Gómez", INDRA, "laura@indra.es", "600 123 456");
        when(repositorio.guardar(nuevo)).thenReturn(nuevo);

        servicio.crear(nuevo);

        verify(repositorio).guardar(nuevo);
    }

    @Test
    @DisplayName("Un email sin @ no es válido")
    void emailNoValido() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(contacto(null, "Laura", INDRA, "laura.indra.es", "")));
        assertEquals("El email no es válido. Ejemplo: nombre@empresa.com", error.getMessage());
        verify(repositorio, never()).guardar(any());
    }

    @Test
    @DisplayName("Un teléfono con letras no es válido")
    void telefonoNoValido() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(contacto(null, "Laura", INDRA, "", "6OO-12")));
    }

    @Test
    @DisplayName("El email y el teléfono son opcionales")
    void sinEmailNiTelefono() {
        Contacto nuevo = contacto(null, "Laura", INDRA, "", null);
        when(repositorio.guardar(nuevo)).thenReturn(nuevo);

        servicio.crear(nuevo);

        verify(repositorio).guardar(nuevo);
    }

    @Test
    @DisplayName("Un contacto necesita nombre y empresa")
    void obligatorios() {
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(contacto(null, " ", INDRA, "", "")));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(contacto(null, "Laura", null, "", "")));
    }

    @Test
    @DisplayName("Borrar un contacto que no existe da un error claro")
    void borrarNoExiste() {
        when(repositorio.buscarPorId(5)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> servicio.borrar(5));
    }
}
