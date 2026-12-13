package edu.ec.monster.ORM_JAVA_GR03;

import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.PerfilGuardarRequest;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.PerfilResumen;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Estado;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Perfil;
import edu.ec.monster.ORM_JAVA_GR03.repository.EstadoRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.OpcPerRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.PerfilRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuPerRepository;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilServicio;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de PerfilServicio sin base de datos. */
@ExtendWith(MockitoExtension.class)
class PerfilServicioTest {

    @Mock private PerfilRepository perfilRepository;
    @Mock private UsuPerRepository usuPerRepository;
    @Mock private EstadoRepository estadoRepository;
    @Mock private OpcPerRepository opcPerRepository;

    private PerfilServicio servicio;

    @BeforeEach
    void preparar() {
        servicio = new PerfilServicio(perfilRepository, usuPerRepository, estadoRepository, opcPerRepository);
    }

    private static Perfil perfil(String codigo, String nombre, boolean activo) {
        Perfil p = new Perfil();
        p.setCodigoPerfil(codigo);
        p.setNombre(nombre);
        p.setActivo(activo);
        return p;
    }

    private static Estado estado(String codigo) {
        Estado e = new Estado();
        e.setCodigoEstado(codigo);
        return e;
    }

    @Test
    void crearGeneraP01CuandoNoHayCorrelativos() {
        when(perfilRepository.codigosCorrelativos()).thenReturn(List.of());
        when(perfilRepository.existsByNombreIgnoreCaseAndCodigoPerfilNot("Auditoria", "P01")).thenReturn(false);
        when(estadoRepository.findById("A")).thenReturn(Optional.of(estado("A")));
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenAnswer(i -> i.getArgument(0));

        PerfilResumen r = servicio.crear(new PerfilGuardarRequest("  Auditoria  ", " desc ", "  "));

        assertEquals("P01", r.codigo());
        assertEquals("Auditoria", r.nombre());
        assertEquals("desc", r.descripcion());
        assertNull(r.observaciones());
        assertTrue(r.activo());
        assertFalse(r.protegido());
        assertEquals(0L, r.usuariosAsignados());
        assertEquals(0L, r.opcionesAsignadas());
    }

    @Test
    void crearGeneraP02DespuesDeP01IgnorandoCodigosNoCorrelativos() {
        when(perfilRepository.codigosCorrelativos()).thenReturn(List.of("P01", "ADM"));
        when(perfilRepository.existsByNombreIgnoreCaseAndCodigoPerfilNot("Otro", "P02")).thenReturn(false);
        when(estadoRepository.findById("A")).thenReturn(Optional.of(estado("A")));
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals("P02", servicio.crear(new PerfilGuardarRequest("Otro", null, null)).codigo());
    }

    @Test
    void crearConNombreDuplicadoResponde400() {
        when(perfilRepository.codigosCorrelativos()).thenReturn(List.of());
        when(perfilRepository.existsByNombreIgnoreCaseAndCodigoPerfilNot("Enfermeria", "P01")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(new PerfilGuardarRequest("  Enfermeria ", null, null)));
        verify(perfilRepository, never()).saveAndFlush(any());
    }

    @Test
    void nombreSeNormalizaColapsandoEspacios() {
        when(perfilRepository.codigosCorrelativos()).thenReturn(List.of());
        when(perfilRepository.existsByNombreIgnoreCaseAndCodigoPerfilNot("Jefe de area", "P01")).thenReturn(false);
        when(estadoRepository.findById("A")).thenReturn(Optional.of(estado("A")));
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals("Jefe de area", servicio.crear(new PerfilGuardarRequest(" Jefe   de   area ", null, null)).nombre());
    }

    @Test
    void crearConNombreEnBlancoResponde400() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(new PerfilGuardarRequest("   ", null, null)));
    }

    @Test
    void siguienteCodigoUsaPrimerHuecoCuandoExisteP99() {
        List<String> todos = IntStream.rangeClosed(1, 99).filter(n -> n != 7)
                .mapToObj(n -> String.format("P%02d", n)).collect(Collectors.toList());
        when(perfilRepository.codigosCorrelativos()).thenReturn(todos);

        assertEquals("P07", servicio.generarSiguienteCodigo());
    }

    @Test
    void siguienteCodigoConRangoCompletoResponde409() {
        List<String> todos = IntStream.rangeClosed(1, 99).mapToObj(n -> String.format("P%02d", n)).toList();
        when(perfilRepository.codigosCorrelativos()).thenReturn(todos);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, servicio::generarSiguienteCodigo);
        assertEquals(409, ex.getStatusCode().value());
    }

    @Test
    void actualizarAdmResponde400() {
        when(perfilRepository.findById("ADM")).thenReturn(Optional.of(perfil("ADM", "Administrador", true)));

        assertThrows(IllegalArgumentException.class,
                () -> servicio.actualizar("adm", new PerfilGuardarRequest("Otro", null, null)));
        verify(perfilRepository, never()).saveAndFlush(any());
    }

    @Test
    void actualizarPerfilInexistenteResponde404() {
        when(perfilRepository.findById("P50")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> servicio.actualizar("P50", new PerfilGuardarRequest("X", null, null)));
        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    void actualizarConservaCodigoYValidaNombreContraOtrosPerfiles() {
        Perfil p = perfil("P01", "Viejo", true);
        when(perfilRepository.findById("P01")).thenReturn(Optional.of(p));
        when(perfilRepository.existsByNombreIgnoreCaseAndCodigoPerfilNot("Nuevo", "P01")).thenReturn(false);
        when(perfilRepository.saveAndFlush(p)).thenReturn(p);
        when(usuPerRepository.contarVigentes("P01")).thenReturn(3L);

        PerfilResumen r = servicio.actualizar("P01", new PerfilGuardarRequest("Nuevo", "d", "o"));

        assertEquals("P01", r.codigo());
        assertEquals("Nuevo", r.nombre());
        assertEquals(3L, r.usuariosAsignados());
    }

    @Test
    void desactivarAdmResponde400() {
        when(perfilRepository.findById("ADM")).thenReturn(Optional.of(perfil("ADM", "Administrador", true)));

        assertThrows(IllegalArgumentException.class, () -> servicio.desactivar("ADM"));
        verify(perfilRepository, never()).saveAndFlush(any());
    }

    @Test
    void desactivarConUsuariosVigentesResponde400ConMensajeDelContrato() {
        when(perfilRepository.findById("ENF")).thenReturn(Optional.of(perfil("ENF", "Enfermeria", true)));
        when(usuPerRepository.contarVigentes("ENF")).thenReturn(2L);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> servicio.desactivar("ENF"));
        assertEquals("No se puede eliminar un perfil con usuarios asignados", ex.getMessage());
        verify(perfilRepository, never()).saveAndFlush(any());
    }

    @Test
    void desactivarEsLogico() {
        Perfil p = perfil("P01", "Auditoria", true);
        Estado inactivo = estado("I");
        when(perfilRepository.findById("P01")).thenReturn(Optional.of(p));
        when(usuPerRepository.contarVigentes("P01")).thenReturn(0L);
        when(estadoRepository.findById("I")).thenReturn(Optional.of(inactivo));

        servicio.desactivar("P01");

        ArgumentCaptor<Perfil> captor = ArgumentCaptor.forClass(Perfil.class);
        verify(perfilRepository).saveAndFlush(captor.capture());
        assertFalse(captor.getValue().getActivo());
        assertSame(inactivo, captor.getValue().getEstado());
        verify(perfilRepository, never()).delete(any());
        verify(perfilRepository, never()).deleteById(anyString());
    }

    @Test
    void listarCombinaTotalesYMarcaAdmComoProtegido() {
        Perfil adm = perfil("ADM", "Administrador", true);
        Perfil enf = perfil("ENF", "Enfermeria", true);
        when(perfilRepository.findAllByOrderByCodigoPerfilAsc()).thenReturn(List.of(adm, enf));
        when(usuPerRepository.contarVigentesPorPerfil()).thenReturn(List.<Object[]>of(new Object[] {"ADM", 2L}));
        when(opcPerRepository.contarOpcionesVigentesPorPerfil())
                .thenReturn(List.<Object[]>of(new Object[] {"ADM", 7L}));

        List<PerfilResumen> lista = servicio.listar(null);

        assertEquals(2, lista.size());
        assertTrue(lista.get(0).protegido());
        assertEquals(2L, lista.get(0).usuariosAsignados());
        assertFalse(lista.get(1).protegido());
        assertEquals(0L, lista.get(1).usuariosAsignados());
        assertEquals(7L, lista.get(0).opcionesAsignadas());
        assertEquals(0L, lista.get(1).opcionesAsignadas());
    }

    @Test
    void obtenerIncluyeUsuariosYOpcionesVigentes() {
        when(perfilRepository.findById("ENF")).thenReturn(Optional.of(perfil("ENF", "Enfermeria", true)));
        when(usuPerRepository.contarVigentes("ENF")).thenReturn(1L);
        when(opcPerRepository.contarOpcionesVigentes("ENF")).thenReturn(3L);

        PerfilResumen r = servicio.obtener(" enf ");

        assertEquals(1L, r.usuariosAsignados());
        assertEquals(3L, r.opcionesAsignadas());
    }

    @Test
    void listarConFiltroActivoUsaLaConsultaFiltrada() {
        when(perfilRepository.findByActivoOrderByCodigoPerfilAsc(false)).thenReturn(List.of(perfil("P01", "X", false)));
        when(usuPerRepository.contarVigentesPorPerfil()).thenReturn(List.of());

        List<PerfilResumen> lista = servicio.listar(false);

        assertEquals(1, lista.size());
        assertFalse(lista.get(0).activo());
        verify(perfilRepository, never()).findAllByOrderByCodigoPerfilAsc();
    }
}
