package edu.ec.monster.ORM_JAVA_GR03;

import edu.ec.monster.ORM_JAVA_GR03.controlador.PerfilControlador;
import edu.ec.monster.ORM_JAVA_GR03.controlador.PerfilVistaControlador;
import edu.ec.monster.ORM_JAVA_GR03.controlador.UsuarioPerfilControlador;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AsignacionPerfilDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AsignarUsuariosRequest;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.PerfilGuardarRequest;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.PerfilResumen;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.UsuarioAsignableDto;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Persona;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.UsuarioPerfilServicio;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Vista /perfiles, API REST de perfiles, DTOs e interceptor (opcion PER) con MockMvc standalone. */
@ExtendWith(MockitoExtension.class)
class PerfilVistaYControladorTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @Mock private LoginServicio loginServicio;
    @Mock private PerfilServicio perfilServicio;
    @Mock private UsuarioPerfilServicio usuarioPerfilServicio;

    private MockMvc mvcVista;
    private MockMvc mvcApi;

    @BeforeAll
    static void iniciarValidador() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        validatorFactory.close();
    }

    @BeforeEach
    void configurar() {
        InternalResourceViewResolver resolver = new InternalResourceViewResolver();
        resolver.setPrefix("/WEB-INF/jsp/");
        resolver.setSuffix(".jsp");
        mvcVista = MockMvcBuilders.standaloneSetup(new PerfilVistaControlador(loginServicio, perfilServicio))
                .setViewResolvers(resolver).build();
        mvcApi = MockMvcBuilders.standaloneSetup(new PerfilControlador(perfilServicio),
                new UsuarioPerfilControlador(usuarioPerfilServicio)).build();
    }

    private static PerfilResumen resumen(String codigo) {
        return new PerfilResumen(codigo, "Auditoria", "d", null, true, 0L, 0L, false);
    }

    private static MockHttpSession sesion(String codigo) {
        MockHttpSession s = new MockHttpSession();
        s.setAttribute(SesionInterceptor.ATRIBUTO_USUARIO, codigo);
        return s;
    }

    // ------------------------------------------------------------------ DTOs

    @Test
    void perfilGuardarRequestValidaNombreYLongitudes() {
        assertTrue(validator.validate(new PerfilGuardarRequest("Auditoria", "d", "o")).isEmpty());
        assertFalse(validator.validate(new PerfilGuardarRequest("  ", null, null)).isEmpty());
        assertFalse(validator.validate(new PerfilGuardarRequest("x".repeat(101), null, null)).isEmpty());
        assertFalse(validator.validate(new PerfilGuardarRequest("ok", "x".repeat(501), null)).isEmpty());
        assertFalse(validator.validate(new PerfilGuardarRequest("ok", null, "x".repeat(5001))).isEmpty());
    }

    @Test
    void asignarUsuariosRequestExigeCodigosYLimitaAmbito() {
        assertTrue(validator.validate(new AsignarUsuariosRequest(List.of("U00002"), null)).isEmpty());
        assertFalse(validator.validate(new AsignarUsuariosRequest(List.of(), null)).isEmpty());
        assertFalse(validator.validate(new AsignarUsuariosRequest(null, null)).isEmpty());
        assertFalse(validator.validate(new AsignarUsuariosRequest(List.of("U00002"), "x".repeat(256))).isEmpty());
    }

    @Test
    void dtosExponenContratoDeCampos() {
        PerfilResumen r = new PerfilResumen("ADM", "Administrador", "d", "o", true, 2L, 5L, true);
        assertEquals("ADM", r.codigo());
        assertEquals(2L, r.usuariosAsignados());
        assertEquals(5L, r.opcionesAsignadas());
        assertTrue(r.protegido());
        UsuarioAsignableDto u = new UsuarioAsignableDto("U00001", "demo.sigh", "Ana Ejemplo");
        AsignacionPerfilDto a = new AsignacionPerfilDto(List.of(u), List.of());
        assertEquals(List.of(u), a.asignados());
        assertTrue(a.disponibles().isEmpty());
    }

    // ------------------------------------------------------------------ vista /perfiles

    @Test
    void getPerfilesSinSesionRedirigeALoginExpirada() throws Exception {
        MockHttpSession s = new MockHttpSession();

        mvcVista.perform(get("/perfiles").session(s))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?expirada"));
        assertTrue(s.isInvalid());
        verifyNoInteractions(perfilServicio);
    }

    @Test
    void getPerfilesSinOpcionPerRedirigeASinPermiso() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setCodigoUsuario("U00002");
        when(loginServicio.buscarPorCodigo("U00002")).thenReturn(Optional.of(usuario));
        when(loginServicio.tieneOpcion("U00002", "PER")).thenReturn(false);

        mvcVista.perform(get("/perfiles").session(sesion("U00002")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio?sinPermiso"));
        verifyNoInteractions(perfilServicio);
    }

    @Test
    void getPerfilesConPerDespachaVistaConModelo() throws Exception {
        Persona persona = new Persona();
        Usuario usuario = new Usuario();
        usuario.setCodigoUsuario("U00001");
        usuario.setPersona(persona);
        when(loginServicio.buscarPorCodigo("U00001")).thenReturn(Optional.of(usuario));
        when(loginServicio.tieneOpcion("U00001", "PER")).thenReturn(true);
        when(perfilServicio.listar(null)).thenReturn(List.of(resumen("P01")));

        mvcVista.perform(get("/perfiles").session(sesion("U00001")))
                .andExpect(status().isOk())
                .andExpect(view().name("perfiles"))
                .andExpect(forwardedUrl("/WEB-INF/jsp/perfiles.jsp"))
                .andExpect(model().attribute("puedeGestionarPerfiles", true))
                .andExpect(model().attributeExists("usuario", "persona", "listaPerfiles"));
    }

    // ------------------------------------------------------------------ API

    @Test
    void getListaPerfilesPasaElFiltroActivo() throws Exception {
        when(perfilServicio.listar(true)).thenReturn(List.of(resumen("P01")));

        mvcApi.perform(get("/api/perfiles").param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("P01"))
                .andExpect(jsonPath("$[0].usuariosAsignados").value(0))
                .andExpect(jsonPath("$[0].opcionesAsignadas").value(0))
                .andExpect(jsonPath("$[0].protegido").value(false));
    }

    @Test
    void postPerfilResponde201() throws Exception {
        when(perfilServicio.crear(any(PerfilGuardarRequest.class))).thenReturn(resumen("P01"));

        mvcApi.perform(post("/api/perfiles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Auditoria\",\"descripcion\":\"d\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("P01"));
    }

    @Test
    void reglaDeNegocioSeTraduceA400ConMensaje() throws Exception {
        when(perfilServicio.crear(any(PerfilGuardarRequest.class)))
                .thenThrow(new IllegalArgumentException("Ya existe un perfil con ese nombre."));

        mvcApi.perform(post("/api/perfiles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Auditoria\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un perfil con ese nombre."));
    }

    @Test
    void putYDeleteDelegaEnElServicio() throws Exception {
        when(perfilServicio.actualizar(eq("P01"), any(PerfilGuardarRequest.class))).thenReturn(resumen("P01"));

        mvcApi.perform(put("/api/perfiles/P01").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Auditoria\"}"))
                .andExpect(status().isOk());
        mvcApi.perform(delete("/api/perfiles/P01")).andExpect(status().isNoContent());
        verify(perfilServicio).desactivar("P01");
    }

    @Test
    void eliminarPerfilConUsuariosResponde400ConMensajeDelContrato() throws Exception {
        org.mockito.Mockito.doThrow(new IllegalArgumentException("No se puede eliminar un perfil con usuarios asignados"))
                .when(perfilServicio).desactivar("ENF");

        mvcApi.perform(delete("/api/perfiles/ENF"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No se puede eliminar un perfil con usuarios asignados"));
    }

    @Test
    void asignarUsaElUsuarioEnSesionComoAsignador() throws Exception {
        AsignacionPerfilDto dto = new AsignacionPerfilDto(
                List.of(new UsuarioAsignableDto("U00002", "luis.mora", "Luis Mora")), List.of());
        when(usuarioPerfilServicio.asignar(eq("ENF"), any(AsignarUsuariosRequest.class), eq("U00001"))).thenReturn(dto);

        mvcApi.perform(post("/api/perfiles/ENF/usuarios").session(sesion("U00001"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigosUsuario\":[\"U00002\"],\"ambito\":\"Turno\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asignados[0].codigoUsuario").value("U00002"))
                .andExpect(jsonPath("$.disponibles").isEmpty());
    }

    @Test
    void retirarUsaElUsuarioEnSesionYTraduceErroresA400() throws Exception {
        when(usuarioPerfilServicio.retirar("ADM", "U00001", "U00001"))
                .thenThrow(new IllegalArgumentException("No puede retirarse a si mismo del perfil ADM."));

        mvcApi.perform(delete("/api/perfiles/ADM/usuarios/U00001").session(sesion("U00001")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No puede retirarse a si mismo del perfil ADM."));
    }

    @Test
    void listarUsuariosDelPerfil() throws Exception {
        when(usuarioPerfilServicio.listar("ENF")).thenReturn(new AsignacionPerfilDto(List.of(), List.of()));

        mvcApi.perform(get("/api/perfiles/ENF/usuarios")).andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ interceptor

    /** Rutas del CRUD generico que el interceptor debe proteger con PER. */
    @org.springframework.web.bind.annotation.RestController
    static class CrudGenericoFalso {
        @org.springframework.web.bind.annotation.GetMapping({"/api/usuarios", "/api/opciones"})
        List<String> listar() {
            return List.of();
        }
    }

    private MockMvc mvcConInterceptor() {
        return MockMvcBuilders.standaloneSetup(new PerfilControlador(perfilServicio),
                        new UsuarioPerfilControlador(usuarioPerfilServicio),
                        new PerfilVistaControlador(loginServicio, perfilServicio),
                        new CrudGenericoFalso())
                .addInterceptors(new SesionInterceptor(loginServicio)).build();
    }

    @Test
    void interceptorSinSesionResponde401EnApi() throws Exception {
        mvcConInterceptor().perform(get("/api/perfiles")).andExpect(status().isUnauthorized());
    }

    @Test
    void interceptorSinPerResponde403EnApiPerfilesUsuariosYOpciones() throws Exception {
        when(loginServicio.tieneOpcion("U00002", "PER")).thenReturn(false);
        MockMvc mvc = mvcConInterceptor();

        for (String ruta : new String[] {"/api/perfiles", "/api/perfiles/ENF/usuarios", "/api/usuarios", "/api/opciones"}) {
            mvc.perform(get(ruta).session(sesion("U00002"))).andExpect(status().isForbidden());
        }
        verifyNoInteractions(perfilServicio, usuarioPerfilServicio);
    }

    @Test
    void interceptorSinPerRedirigeLaVistaPerfiles() throws Exception {
        when(loginServicio.tieneOpcion("U00002", "PER")).thenReturn(false);

        mvcConInterceptor().perform(get("/perfiles").session(sesion("U00002")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio?sinPermiso"));
    }

    @Test
    void interceptorConPerPermiteLaApi() throws Exception {
        when(loginServicio.tieneOpcion("U00001", "PER")).thenReturn(true);
        when(perfilServicio.listar(null)).thenReturn(List.of());

        mvcConInterceptor().perform(get("/api/perfiles").session(sesion("U00001"))).andExpect(status().isOk());
    }
}
