package edu.ec.monster.ORM_JAVA_GR03;

import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AccesosPerfilDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.GuardarAccesosRequest;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.OpcionAccesoDto;
import edu.ec.monster.ORM_JAVA_GR03.modelo.OpcPer;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Opcion;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Perfil;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Sistema;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.repository.OpcPerRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.OpcionRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuarioRepository;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilOpcionServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilServicio;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de PerfilOpcionServicio sin base de datos. */
@ExtendWith(MockitoExtension.class)
class PerfilOpcionServicioTest {

    @Mock private OpcPerRepository opcPerRepository;
    @Mock private OpcionRepository opcionRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PerfilServicio perfilServicio;
    @Captor private ArgumentCaptor<List<OpcPer>> guardados;

    private PerfilOpcionServicio servicio;

    @BeforeEach
    void preparar() {
        servicio = new PerfilOpcionServicio(opcPerRepository, opcionRepository, usuarioRepository, perfilServicio);
    }

    private static Perfil perfil(String codigo, boolean activo) {
        Perfil p = new Perfil();
        p.setCodigoPerfil(codigo);
        p.setNombre("Perfil " + codigo);
        p.setActivo(activo);
        return p;
    }

    private static Opcion opcion(String codigo) {
        Sistema sistema = new Sistema();
        sistema.setCodigoSistema("SG");
        sistema.setNombre("Seguridad");
        Opcion o = new Opcion();
        o.setCodigoOpcion(codigo);
        o.setNombre("Opcion " + codigo);
        o.setModulo("Personal");
        o.setOperacion("Mantenimiento");
        o.setActivo(true);
        o.setSistema(sistema);
        return o;
    }

    private static OpcPer permiso(String codigo, String opcion) {
        OpcPer p = new OpcPer();
        p.setCodigoPermiso(codigo);
        p.setOpcion(opcion(opcion));
        p.setVigente(true);
        p.setDesde(LocalDateTime.of(2026, 1, 1, 8, 0));
        p.setAmbito("Inicial");
        return p;
    }

    private void conPerfil(String codigo, boolean activo) {
        when(perfilServicio.buscar(codigo)).thenReturn(perfil(codigo, activo));
    }

    private Usuario conPerfilEditableYSesion() {
        conPerfil("ENF", true);
        Usuario usuario = new Usuario();
        usuario.setCodigoUsuario("U00001");
        when(usuarioRepository.findById("U00001")).thenReturn(Optional.of(usuario));
        return usuario;
    }

    private void conCatalogo(String... codigos) {
        when(opcionRepository.listarActivas())
                .thenReturn(Arrays.stream(codigos).map(PerfilOpcionServicioTest::opcion).toList());
    }

    private static List<String> asignadas(AccesosPerfilDto dto) {
        return dto.opciones().stream().filter(OpcionAccesoDto::asignada).map(OpcionAccesoDto::codigoOpcion).toList();
    }

    private AccesosPerfilDto guardar(String... codigos) {
        return servicio.guardar("ENF", new GuardarAccesosRequest(Arrays.asList(codigos), null), "U00001");
    }

    private void verificarSinCambios() throws Exception {
        verify(opcPerRepository, never()).saveAllAndFlush(any());
    }

    // ------------------------------------------------------------------ listar

    @Test
    void listarDevuelveElCatalogoCompletoMarcandoLasVigentes() {
        conPerfil("ENF", true);
        conCatalogo("CAR", "REP");
        when(opcPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of(permiso("OPL002", "CAR")));

        AccesosPerfilDto dto = servicio.listar("ENF");

        assertEquals("ENF", dto.codigoPerfil());
        assertTrue(dto.activo());
        assertFalse(dto.protegido());
        OpcionAccesoDto car = dto.opciones().get(0);
        assertTrue(car.asignada());
        assertEquals(LocalDateTime.of(2026, 1, 1, 8, 0), car.fechaAsignacion());
        assertEquals("Inicial", car.ambito());
        assertEquals("SG", car.codigoSistema());
        assertEquals("Seguridad", car.nombreSistema());
        OpcionAccesoDto rep = dto.opciones().get(1);
        assertFalse(rep.asignada());
        assertNull(rep.fechaAsignacion());
        assertNull(rep.ambito());
    }

    @Test
    void listarPermiteConsultarAdmYPerfilesInactivos() {
        conPerfil("ADM", true);
        conPerfil("P01", false);
        conCatalogo("CAR");

        assertTrue(servicio.listar("ADM").protegido());
        assertFalse(servicio.listar("P01").activo());
    }

    @Test
    void listarPerfilInexistenteResponde404() {
        when(perfilServicio.buscar("XXX")).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> servicio.listar("XXX"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(opcPerRepository, opcionRepository);
    }

    // ------------------------------------------------------------------ reglas de negocio

    @Test
    void guardarEnAdmSeRechaza() throws Exception {
        conPerfil("ADM", true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> servicio.guardar("ADM", new GuardarAccesosRequest(List.of(), null), "U00001"));

        assertEquals("No se pueden modificar los accesos del perfil ADM: es un perfil protegido del sistema.",
                ex.getMessage());
        verificarSinCambios();
    }

    @Test
    void guardarEnPerfilInactivoSeRechaza() throws Exception {
        conPerfil("ENF", false);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> guardar("CAR"));

        assertEquals("No se pueden modificar los accesos de un perfil inactivo.", ex.getMessage());
        verificarSinCambios();
    }

    @Test
    void guardarConUnaOpcionInexistenteOInactivaNoAplicaNada() throws Exception {
        conPerfilEditableYSesion();
        conCatalogo("CAR");

        // Las opciones inactivas no forman parte del catalogo, por eso se rechazan igual que las inexistentes.
        assertThrows(IllegalArgumentException.class, () -> guardar("CAR", "ZZZ"));

        verificarSinCambios();
        verify(opcPerRepository, never()).vigentesPorPerfil("ENF");
    }

    @Test
    void guardarConCodigoNuloOEnBlancoSeRechaza() throws Exception {
        conPerfilEditableYSesion();
        conCatalogo("CAR");

        assertThrows(IllegalArgumentException.class, () -> guardar("CAR", null));
        assertThrows(IllegalArgumentException.class, () -> guardar("  "));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.guardar("ENF", new GuardarAccesosRequest(null, null), "U00001"));

        verificarSinCambios();
    }

    @Test
    void guardarSinSesionResponde401() throws Exception {
        conPerfil("ENF", true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> servicio.guardar("ENF", new GuardarAccesosRequest(List.of(), null), null));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verificarSinCambios();
    }

    // ------------------------------------------------------------------ guardado en bloque

    @Test
    void guardarInsertaSoloLasNuevasConCorrelativoYAuditoria() throws Exception {
        Usuario sesion = conPerfilEditableYSesion();
        conCatalogo("CAR", "REP", "EMP");
        OpcPer car = permiso("OPL002", "CAR");
        when(opcPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of(car));
        when(opcPerRepository.codigosCorrelativos()).thenReturn(List.of("OPL001", "OPL007", "OPLXYZ"));
        LocalDateTime antes = LocalDateTime.now();

        AccesosPerfilDto dto = guardar(" rep ", "CAR", "REP", "EMP");

        verify(opcPerRepository, times(1)).saveAllAndFlush(guardados.capture());
        List<OpcPer> nuevas = guardados.getValue();
        assertEquals(List.of("OPL008", "OPL009"), nuevas.stream().map(OpcPer::getCodigoPermiso).toList());
        assertEquals(List.of("REP", "EMP"), nuevas.stream().map(p -> p.getOpcion().getCodigoOpcion()).toList());
        for (OpcPer nueva : nuevas) {
            assertTrue(nueva.getVigente());
            assertNull(nueva.getHasta());
            assertFalse(nueva.getDesde().isBefore(antes));
            assertSame(sesion, nueva.getConcedidoPor());
            assertEquals(PerfilOpcionServicio.AMBITO_POR_DEFECTO, nueva.getAmbito());
        }
        assertTrue(car.getVigente());
        assertNull(car.getHasta());
        assertEquals(List.of("CAR", "REP", "EMP"), asignadas(dto));
    }

    @Test
    void desmarcarRetiraLogicamenteSinBorrar() throws Exception {
        conPerfilEditableYSesion();
        conCatalogo("CAR", "REP");
        OpcPer car = permiso("OPL002", "CAR");
        OpcPer rep = permiso("OPL004", "REP");
        when(opcPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of(car, rep));

        AccesosPerfilDto dto = guardar("CAR");

        assertFalse(rep.getVigente());
        assertNotNull(rep.getHasta());
        assertTrue(car.getVigente());
        verify(opcPerRepository).saveAllAndFlush(List.of(rep));
        verify(opcPerRepository, never()).delete(any());
        assertEquals(List.of("CAR"), asignadas(dto));
    }

    @Test
    void volverAMarcarCreaUnaFilaNueva() throws Exception {
        conPerfilEditableYSesion();
        conCatalogo("REP");
        when(opcPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of());
        when(opcPerRepository.codigosCorrelativos()).thenReturn(List.of("OPL004"));

        servicio.guardar("ENF", new GuardarAccesosRequest(List.of("REP"), "  Turno noche  "), "U00001");

        verify(opcPerRepository).saveAllAndFlush(guardados.capture());
        assertEquals("OPL005", guardados.getValue().get(0).getCodigoPermiso());
        assertEquals("Turno noche", guardados.getValue().get(0).getAmbito());
    }

    @Test
    void listaVaciaRetiraTodasLasVigentes() throws Exception {
        conPerfilEditableYSesion();
        conCatalogo("CAR");
        // "OLD" ya no esta en el catalogo (opcion inactiva): tambien se retira.
        List<OpcPer> vigentes = new ArrayList<>(List.of(permiso("OPL002", "CAR"), permiso("OPL003", "OLD")));
        when(opcPerRepository.vigentesPorPerfil("ENF")).thenReturn(vigentes);

        AccesosPerfilDto dto = guardar();

        assertTrue(vigentes.stream().noneMatch(OpcPer::getVigente));
        assertTrue(vigentes.stream().allMatch(p -> p.getHasta() != null));
        assertTrue(asignadas(dto).isEmpty());
        verify(opcPerRepository, never()).codigosCorrelativos();
    }

    @Test
    void sinCambiosNoEscribe() throws Exception {
        conPerfilEditableYSesion();
        conCatalogo("CAR");
        when(opcPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of(permiso("OPL002", "CAR")));

        guardar("CAR");

        verificarSinCambios();
    }

    @Test
    void rangoAgotadoResponde409SinModificarNada() throws Exception {
        conPerfilEditableYSesion();
        conCatalogo("CAR", "REP");
        OpcPer car = permiso("OPL002", "CAR");
        when(opcPerRepository.vigentesPorPerfil("ENF")).thenReturn(List.of(car));
        when(opcPerRepository.codigosCorrelativos()).thenReturn(List.of("OPL999"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> guardar("REP"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(car.getVigente());
        verificarSinCambios();
    }
}
