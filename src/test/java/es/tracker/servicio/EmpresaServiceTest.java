package es.tracker.servicio;

import es.tracker.modelo.Empresa;
import es.tracker.modelo.ResumenEmpresa;
import es.tracker.repositorio.RepositorioEmpresas;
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
import java.util.NoSuchElementException;
import java.util.Optional;

import static es.tracker.Datos.empresa;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private SessionFactory sf;

    @Mock
    private RepositorioEmpresas repositorio;

    private EmpresaService servicio;

    @BeforeEach
    void preparar() {
        servicio = new EmpresaService(sf, repositorio);
    }

    @Test
    @DisplayName("No se puede crear una empresa con un nombre que ya existe")
    void crearConNombreRepetido() {
        when(repositorio.buscarPorNombre("indra")).thenReturn(Optional.of(empresa(1, "Indra")));

        assertThrows(IllegalArgumentException.class, () -> servicio.crear(empresa(null, "indra")));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    @DisplayName("Al editar una empresa se puede dejar su mismo nombre y se copian los datos nuevos")
    void editarConservandoElNombre() {
        Empresa guardada = empresa(1, "Indra");
        Empresa cambios = empresa(1, "Indra");
        cambios.setSector("Consultoría");
        when(repositorio.buscarPorNombre("Indra")).thenReturn(Optional.of(guardada));
        when(repositorio.buscarPorId(1)).thenReturn(Optional.of(guardada));

        servicio.actualizar(cambios);

        assertEquals("Consultoría", guardada.getSector());
    }

    @Test
    @DisplayName("Una web que no empieza por http:// o https:// no es válida")
    void webNoValida() {
        Empresa sopra = empresa(null, "Sopra");
        sopra.setWeb("sopra.com");

        assertThrows(IllegalArgumentException.class, () -> servicio.crear(sopra));
    }

    @Test
    @DisplayName("El nombre y el sector son obligatorios")
    void obligatorios() {
        Empresa sinSector = empresa(null, "Sopra");
        sinSector.setSector("  ");

        assertThrows(IllegalArgumentException.class, () -> servicio.crear(empresa(null, " ")));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(sinSector));
    }

    @Test
    @DisplayName("Las empresas sin candidaturas salen con 0")
    void resumenConCero() {
        Empresa indra = empresa(1, "Indra");
        Empresa sopra = empresa(2, "Sopra");
        when(repositorio.contarOfertasPorEmpresa()).thenReturn(Map.of(1, 3L));
        when(repositorio.listar()).thenReturn(List.of(indra, sopra));

        assertEquals(List.of(new ResumenEmpresa(indra, 3L), new ResumenEmpresa(sopra, 0L)),
                servicio.listarConNumeroDeOfertas());
    }

    @Test
    @DisplayName("Borrar una empresa que no existe da un error")
    void borrarNoExiste() {
        when(repositorio.buscarPorId(42)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> servicio.borrar(42));
    }
}
