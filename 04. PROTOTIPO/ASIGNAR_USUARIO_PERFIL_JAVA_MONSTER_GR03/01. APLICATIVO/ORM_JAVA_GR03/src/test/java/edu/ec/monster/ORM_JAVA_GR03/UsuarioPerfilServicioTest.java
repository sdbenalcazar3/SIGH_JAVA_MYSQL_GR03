package edu.ec.monster.ORM_JAVA_GR03;

import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AsignacionPerfilDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AsignarUsuariosRequest;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Estado;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Perfil;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Persona;
import edu.ec.monster.ORM_JAVA_GR03.modelo.UsuPer;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuPerRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuarioRepository;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.UsuarioPerfilServicio;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de UsuarioPerfilServicio sin base de datos. */
@ExtendWith(MockitoExtension.class)
class UsuarioPerfilServicioTest {

    @Mock private UsuPerRepository usuPerRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PerfilServicio perfilServicio;

    private UsuarioPerfilServicio servicio;

    @BeforeEach
    void preparar() {
        servicio = new UsuarioPerfilServicio(usuPerRepository, usuarioRepository, perfilServicio);
    }

    private static Perfil perfil(String codigo, boolean activo) {
        Perfil p = new Perfil();
        p.setCodigoPerfil(codigo);
        p.setNombre(codigo);
        p.setActivo(activo);
        return p;
    }

    private static Usuario usuario(String codigo, String nombre, String estado) {
        Usuario u = new Usuario();
        u.setCodigoUsuario(codigo);
        u.setUsuario(nombre);
        Estado e = new Estado();
        e.setCodigoEstado(estado);
        u.setEstado(e);
        Persona p = new Persona();
        p.setNombres("Nombre " + codigo);
        p.setApellidos("Apellido");
        u.setPersona(p);
        return u;
    }

    private static UsuPer asignacion(String codigo, Usuario u, Perfil p) {
        UsuPer a = new UsuPer();
        a.setCodigoAsignacion(codigo);
        a.setUsuario(u);
        a.setPerfil(p);
        a.setVigente(true);
        return a;
    }

    @Test
    void listarSeparaAsignadosYDisponibles() {
        Perfil enf = perfil("ENF", true);
        Usuario u1 = usuario("U00001", "demo.sigh", "A");
        Usuario u2 = usuario("U00002", "luis.mora", "A");
        when(perfilServicio.buscar("ENF")).thenReturn(enf);
        when(usuPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of(asignacion("UP0002", u2, enf)));
        when(usuarioRepository.findByEstadoCodigoEstadoOrderByUsuarioAsc("A")).thenReturn(List.of(u1, u2));

        AsignacionPerfilDto dto = servicio.listar("ENF");

        assertEquals(List.of("U00002"), dto.asignados().stream().map(d -> d.codigoUsuario()).toList());
        assertEquals(List.of("U00001"), dto.disponibles().stream().map(d -> d.codigoUsuario()).toList());
        assertEquals("Nombre U00002 Apellido", dto.asignados().get(0).nombreCompleto());
    }

    @Test
    void asignarCreaFilasNuevasConAuditoriaYCodigosCorrelativos() {
        Perfil enf = perfil("ENF", true);
        Usuario asignador = usuario("U00001", "demo.sigh", "A");
        Usuario u2 = usuario("U00002", "luis.mora", "A");
        Usuario u3 = usuario("U00003", "otro", "A");
        when(perfilServicio.buscar("ENF")).thenReturn(enf);
        when(usuarioRepository.findById("U00001")).thenReturn(Optional.of(asignador));
        when(usuarioRepository.findById("U00002")).thenReturn(Optional.of(u2));
        when(usuarioRepository.findById("U00003")).thenReturn(Optional.of(u3));
        when(usuPerRepository.existeVigente("U00002", "ENF")).thenReturn(false);
        when(usuPerRepository.existeVigente("U00003", "ENF")).thenReturn(false);
        when(usuPerRepository.codigosCorrelativos()).thenReturn(List.of("UP0001", "UP0002", "XX"));
        when(usuPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of());
        when(usuarioRepository.findByEstadoCodigoEstadoOrderByUsuarioAsc("A")).thenReturn(List.of());

        servicio.asignar("ENF", new AsignarUsuariosRequest(List.of("u00002", "U00003", "U00002"), "  "), "U00001");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<UsuPer>> captor = ArgumentCaptor.forClass(List.class);
        verify(usuPerRepository).saveAllAndFlush(captor.capture());
        List<UsuPer> filas = captor.getValue();
        assertEquals(2, filas.size());
        assertEquals("UP0003", filas.get(0).getCodigoAsignacion());
        assertEquals("UP0004", filas.get(1).getCodigoAsignacion());
        for (UsuPer fila : filas) {
            assertTrue(fila.getVigente());
            assertNull(fila.getHasta());
            assertNotNull(fila.getDesde());
            assertSame(asignador, fila.getAsignadoPor());
            assertEquals(UsuarioPerfilServicio.AMBITO_POR_DEFECTO, fila.getAmbito());
            assertSame(enf, fila.getPerfil());
        }
    }

    @Test
    void asignarUsaElAmbitoDeLaSolicitud() {
        Perfil enf = perfil("ENF", true);
        Usuario asignador = usuario("U00001", "demo.sigh", "A");
        Usuario u2 = usuario("U00002", "luis.mora", "A");
        when(perfilServicio.buscar("ENF")).thenReturn(enf);
        when(usuarioRepository.findById("U00001")).thenReturn(Optional.of(asignador));
        when(usuarioRepository.findById("U00002")).thenReturn(Optional.of(u2));
        when(usuPerRepository.existeVigente("U00002", "ENF")).thenReturn(false);
        when(usuPerRepository.codigosCorrelativos()).thenReturn(List.of());
        when(usuPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of());
        when(usuarioRepository.findByEstadoCodigoEstadoOrderByUsuarioAsc("A")).thenReturn(List.of());

        servicio.asignar("ENF", new AsignarUsuariosRequest(List.of("U00002"), " Turno noche "), "U00001");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<UsuPer>> captor = ArgumentCaptor.forClass(List.class);
        verify(usuPerRepository).saveAllAndFlush(captor.capture());
        assertEquals("Turno noche", captor.getValue().get(0).getAmbito());
        assertEquals("UP0001", captor.getValue().get(0).getCodigoAsignacion());
    }

    @Test
    void asignarAUsuarioInactivoResponde400SinGuardar() {
        Perfil enf = perfil("ENF", true);
        when(perfilServicio.buscar("ENF")).thenReturn(enf);
        when(usuarioRepository.findById("U00001")).thenReturn(Optional.of(usuario("U00001", "demo.sigh", "A")));
        when(usuarioRepository.findById("U00002")).thenReturn(Optional.of(usuario("U00002", "luis.mora", "I")));

        assertThrows(IllegalArgumentException.class,
                () -> servicio.asignar("ENF", new AsignarUsuariosRequest(List.of("U00002"), null), "U00001"));
        verify(usuPerRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void asignarUsuarioYaVigenteResponde400() {
        Perfil enf = perfil("ENF", true);
        when(perfilServicio.buscar("ENF")).thenReturn(enf);
        when(usuarioRepository.findById("U00001")).thenReturn(Optional.of(usuario("U00001", "demo.sigh", "A")));
        when(usuarioRepository.findById("U00002")).thenReturn(Optional.of(usuario("U00002", "luis.mora", "A")));
        when(usuPerRepository.existeVigente("U00002", "ENF")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> servicio.asignar("ENF", new AsignarUsuariosRequest(List.of("U00002"), null), "U00001"));
        verify(usuPerRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void asignarAPerfilInactivoResponde400() {
        when(perfilServicio.buscar("P01")).thenReturn(perfil("P01", false));

        assertThrows(IllegalArgumentException.class,
                () -> servicio.asignar("P01", new AsignarUsuariosRequest(List.of("U00002"), null), "U00001"));
        verify(usuPerRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void asignarUsuarioInexistenteResponde400() {
        when(perfilServicio.buscar("ENF")).thenReturn(perfil("ENF", true));
        when(usuarioRepository.findById("U00001")).thenReturn(Optional.of(usuario("U00001", "demo.sigh", "A")));
        when(usuarioRepository.findById("U99999")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> servicio.asignar("ENF", new AsignarUsuariosRequest(List.of("U99999"), null), "U00001"));
    }

    @Test
    void asignarSinSesionResponde401() {
        when(perfilServicio.buscar("ENF")).thenReturn(perfil("ENF", true));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> servicio.asignar("ENF", new AsignarUsuariosRequest(List.of("U00002"), null), null));
        assertEquals(401, ex.getStatusCode().value());
    }

    @Test
    void asignarSoloConCodigosEnBlancoResponde400() {
        when(perfilServicio.buscar("ENF")).thenReturn(perfil("ENF", true));
        when(usuarioRepository.findById("U00001")).thenReturn(Optional.of(usuario("U00001", "demo.sigh", "A")));

        assertThrows(IllegalArgumentException.class,
                () -> servicio.asignar("ENF", new AsignarUsuariosRequest(List.of(" "), null), "U00001"));
    }

    @Test
    void retirarEsLogicoConHastaYVigenteEnCero() {
        Perfil enf = perfil("ENF", true);
        UsuPer fila = asignacion("UP0002", usuario("U00002", "luis.mora", "A"), enf);
        when(perfilServicio.buscar("ENF")).thenReturn(enf);
        when(usuPerRepository.buscarVigentes("U00002", "ENF")).thenReturn(List.of(fila));
        when(usuPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of());
        when(usuarioRepository.findByEstadoCodigoEstadoOrderByUsuarioAsc("A")).thenReturn(List.of());

        servicio.retirar("ENF", "U00002", "U00001");

        assertFalse(fila.getVigente());
        assertNotNull(fila.getHasta());
        verify(usuPerRepository).saveAllAndFlush(List.of(fila));
        verify(usuPerRepository, never()).delete(any());
    }

    @Test
    void retirarUsuarioSinAsignacionVigenteResponde400() {
        when(perfilServicio.buscar("ENF")).thenReturn(perfil("ENF", true));
        when(usuPerRepository.buscarVigentes("U00002", "ENF")).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> servicio.retirar("ENF", "U00002", "U00001"));
    }

    @Test
    void retirarUltimoUsuarioDeAdmResponde400() {
        Perfil adm = perfil("ADM", true);
        UsuPer fila = asignacion("UP0001", usuario("U00001", "demo.sigh", "A"), adm);
        when(perfilServicio.buscar("ADM")).thenReturn(adm);
        when(usuPerRepository.buscarVigentes("U00001", "ADM")).thenReturn(List.of(fila));
        when(usuPerRepository.contarVigentes("ADM")).thenReturn(1L);

        assertThrows(IllegalArgumentException.class, () -> servicio.retirar("ADM", "U00001", "U00009"));
        assertTrue(fila.getVigente());
        verify(usuPerRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void retirarseASiMismoDeAdmResponde400AunqueQuedenOtros() {
        Perfil adm = perfil("ADM", true);
        UsuPer fila = asignacion("UP0001", usuario("U00001", "demo.sigh", "A"), adm);
        when(perfilServicio.buscar("ADM")).thenReturn(adm);
        when(usuPerRepository.buscarVigentes("U00001", "ADM")).thenReturn(List.of(fila));

        assertThrows(IllegalArgumentException.class, () -> servicio.retirar("ADM", "U00001", "U00001"));
        verify(usuPerRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void retirarOtroUsuarioDeAdmConVariosVigentesEsValido() {
        Perfil adm = perfil("ADM", true);
        UsuPer fila = asignacion("UP0003", usuario("U00003", "otro", "A"), adm);
        when(perfilServicio.buscar("ADM")).thenReturn(adm);
        when(usuPerRepository.buscarVigentes("U00003", "ADM")).thenReturn(List.of(fila));
        when(usuPerRepository.contarVigentes("ADM")).thenReturn(2L);
        when(usuPerRepository.vigentesPorPerfil("ADM")).thenReturn(List.of());
        when(usuarioRepository.findByEstadoCodigoEstadoOrderByUsuarioAsc("A")).thenReturn(List.of());

        servicio.retirar("ADM", "U00003", "U00001");

        assertFalse(fila.getVigente());
        assertNotNull(fila.getHasta());
    }
}
