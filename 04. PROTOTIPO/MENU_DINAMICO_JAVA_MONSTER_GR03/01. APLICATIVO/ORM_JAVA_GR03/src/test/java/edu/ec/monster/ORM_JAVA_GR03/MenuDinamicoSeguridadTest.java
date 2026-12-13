package edu.ec.monster.ORM_JAVA_GR03;

import edu.ec.monster.ORM_JAVA_GR03.controlador.CuentaControlador;
import edu.ec.monster.ORM_JAVA_GR03.controlador.ErroresControlador;
import edu.ec.monster.ORM_JAVA_GR03.controlador.MenuDinamicoAdvice;
import edu.ec.monster.ORM_JAVA_GR03.controlador.ModuloVistaControlador;
import edu.ec.monster.ORM_JAVA_GR03.controlador.PerfilVistaControlador;
import edu.ec.monster.ORM_JAVA_GR03.controlador.ReporteControlador;
import edu.ec.monster.ORM_JAVA_GR03.controlador.ReporteVistaControlador;
import edu.ec.monster.ORM_JAVA_GR03.dto.reporte.ResumenReportesDto;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Opcion;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.repository.OpcionRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.SistemaRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuarioRepository;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.CargoServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.DepartamentoServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.MenuDinamicoServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.ReporteServicio;
import edu.ec.monster.ORM_JAVA_GR03.utils.SeguridadUtil;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Autorizacion granular del menu dinamico. Usa el LoginServicio real; solo se simulan los repositorios,
 * de modo que cada prueba declara exactamente las opciones efectivas del usuario.
 */
@ExtendWith(MockitoExtension.class)
class MenuDinamicoSeguridadTest {

    private static final String CODIGO = "U00002";

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private SistemaRepository sistemaRepository;
    @Mock private OpcionRepository opcionRepository;
    @Mock private PerfilServicio perfilServicio;
    @Mock private ReporteServicio reporteServicio;
    @Mock private DepartamentoServicio departamentoServicio;
    @Mock private CargoServicio cargoServicio;

    private LoginServicio loginServicio;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        loginServicio = new LoginServicio(usuarioRepository);
        usuario = new Usuario();
        usuario.setCodigoUsuario(CODIGO);
        usuario.setUsuario("luis.mora");
        usuario.setHashClave(SeguridadUtil.sha256("ClaveActual1"));
        lenient().when(usuarioRepository.findById(CODIGO)).thenReturn(Optional.of(usuario));
    }

    private static Opcion opcion(String codigo) {
        Opcion opcion = new Opcion();
        opcion.setCodigoOpcion(codigo);
        opcion.setNombre(codigo);
        opcion.setModulo("Seguridad");
        opcion.setOperacion("Procesos");
        opcion.setActivo(!codigo.equals("REP"));
        return opcion;
    }

    private void conOpciones(String... codigos) {
        lenient().when(usuarioRepository.findOpcionesActivasPorUsuario(eq(CODIGO), any()))
                .thenReturn(Arrays.stream(codigos).map(MenuDinamicoSeguridadTest::opcion).toList());
    }

    private static MockHttpSession sesion() {
        MockHttpSession sesion = new MockHttpSession();
        sesion.setAttribute(SesionInterceptor.ATRIBUTO_USUARIO, CODIGO);
        return sesion;
    }

    /** Responde 200 a cualquier ruta: aisla la decision del interceptor. */
    @Controller
    static class TodasLasRutas {
        @RequestMapping("/**")
        @ResponseBody
        String cualquiera() {
            return "ok";
        }
    }

    private int estado(String metodo, String ruta) throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new TodasLasRutas())
                .addInterceptors(new SesionInterceptor(loginServicio)).build();
        return mvc.perform(request(HttpMethod.valueOf(metodo), URI.create(ruta)).session(sesion()))
                .andReturn().getResponse().getStatus();
    }

    /** Cada fila: metodo, ruta y estado esperado (200, 302 o 403). */
    private void verificar(String... filas) throws Exception {
        for (String fila : filas) {
            String[] partes = fila.split(" ");
            assertEquals(Integer.parseInt(partes[2]), estado(partes[0], partes[1]), fila);
        }
    }

    // ------------------------------------------------------------------ interceptor

    @Test
    void sinOpcionesSoloEntraAInicio() throws Exception {
        conOpciones();
        verificar("GET /inicio 200",
                "GET /cargos 302", "GET /empleados 302", "GET /reportes 302", "GET /perfiles 302",
                "GET /cuenta/cambiar-clave 302", "GET /modulo/SIS 302",
                "GET /api/departamentos 403", "GET /api/cargos 403", "GET /api/empleados 403",
                "GET /api/reportes/resumen 403", "GET /api/perfiles 403", "GET /api/usuarios 403",
                "GET /api/opciones 403", "POST /api/cuenta/cambiar-clave 403");
    }

    @Test
    void soloAupAsignaUsuariosPeroNoGestionaPerfilesNiAccesos() throws Exception {
        conOpciones("AUP");
        verificar("GET /perfiles 200", "GET /api/perfiles 200", "GET /api/perfiles/ENF 200",
                "GET /api/usuarios 200", "GET /api/opciones 200",
                "GET /api/perfiles/ENF/usuarios 200", "POST /api/perfiles/ENF/usuarios 200",
                "DELETE /api/perfiles/ENF/usuarios/U00003 200",
                "POST /api/perfiles 403", "PUT /api/perfiles/ENF 403", "DELETE /api/perfiles/ENF 403",
                "GET /api/perfiles/ENF/opciones 403", "PUT /api/perfiles/ENF/opciones 403",
                "POST /api/usuarios 403", "DELETE /api/opciones/DEP 403");
    }

    @Test
    void soloAopSoloAdministraAccesos() throws Exception {
        conOpciones("AOP");
        verificar("GET /perfiles 200", "PUT /api/perfiles/ENF/opciones 200",
                "GET /api/perfiles/ENF/usuarios 403", "POST /api/perfiles 403");
    }

    @Test
    void soloPerGestionaPerfilesPeroNoAsigna() throws Exception {
        conOpciones("PER");
        verificar("POST /api/perfiles 200", "PUT /api/perfiles/ENF 200", "POST /api/usuarios 200",
                "PUT /api/perfiles/ENF/opciones 403", "POST /api/perfiles/ENF/usuarios 403");
    }

    @Test
    void catalogosGenericosSeLeenConSesionPeroSoloPerEscribe() throws Exception {
        conOpciones();
        verificar("GET /api/sistemas 200", "GET /api/sistemas/SG 200", "GET /api/estados 200",
                "GET /api/estados-civiles 200", "GET /api/generos 200", "HEAD /api/generos 200",
                "POST /api/sistemas 403", "DELETE /api/sistemas/SG 403",
                "POST /api/estados 403", "DELETE /api/estados/A 403",
                "POST /api/estados-civiles 403", "DELETE /api/estados-civiles/S 403",
                "POST /api/generos 403", "DELETE /api/generos/F 403",
                "POST /api/%73istemas 403", "DELETE /api/estados;x=1/A 403");

        conOpciones("AUP", "AOP", "SIS");
        verificar("POST /api/sistemas 403", "DELETE /api/generos/F 403");

        conOpciones("PER");
        verificar("POST /api/sistemas 200", "DELETE /api/sistemas/SG 200",
                "POST /api/estados 200", "DELETE /api/estados/A 200",
                "POST /api/estados-civiles 200", "DELETE /api/estados-civiles/S 200",
                "POST /api/generos 200", "DELETE /api/generos/F 200");
    }

    @Test
    void reportesGranularesInclusoConRutasCodificadas() throws Exception {
        conOpciones("RDP", "RCA");
        verificar("GET /reportes 200", "GET /api/reportes/resumen 200",
                "GET /api/reportes/departamentos 200", "GET /api/reportes/cargos 200",
                "GET /api/reportes/personal 403", "GET /api/%72eportes/personal 403",
                "GET /api/reportes/%70ersonal 403", "GET /api/reportes;x=1/personal 403",
                "GET /%61pi/reportes/personal 403");
    }

    @Test
    void repHistoricoRespaldaLosTresReportes() throws Exception {
        conOpciones("REP");
        verificar("GET /reportes 200", "GET /api/reportes/departamentos 200",
                "GET /api/reportes/cargos 200", "GET /api/reportes/personal 200");
    }

    @Test
    void moduloYCuentaExigenSuPropiaOpcion() throws Exception {
        conOpciones("BCO", "CCP");
        verificar("GET /modulo/BCO 200", "GET /modulo/bco 200", "GET /modulo/SIS 302",
                "GET /modulo/%53IS 302", "GET /cuenta/cambiar-clave 200", "POST /api/cuenta/cambiar-clave 200");
    }

    // ------------------------------------------------------------------ reportes

    private MockMvc mvcReportes() {
        return MockMvcBuilders.standaloneSetup(new ReporteControlador(reporteServicio, loginServicio))
                .setControllerAdvice(new ErroresControlador()).build();
    }

    @Test
    void resumenDevuelveNullEnLosIndicadoresNoAutorizados() throws Exception {
        conOpciones("RDP", "RCA");
        org.mockito.Mockito.when(reporteServicio.obtenerResumen())
                .thenReturn(new ResumenReportesDto(5L, 4L, 7L, 6L, 12L, 10L));

        mvcReportes().perform(get("/api/reportes/resumen").session(sesion()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDepartamentos").value(5))
                .andExpect(jsonPath("$.cargosActivos").value(6))
                .andExpect(jsonPath("$.totalPersonal").isEmpty())
                .andExpect(jsonPath("$.personalActivo").isEmpty());
    }

    @Test
    void descargaNoAutorizadaResponde403AunSinInterceptor() throws Exception {
        conOpciones("RDP");

        mvcReportes().perform(get("/api/reportes/personal").param("formato", "pdf").session(sesion()))
                .andExpect(status().isForbidden());
        mvcReportes().perform(get("/api/reportes/cargos").session(sesion()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(reporteServicio);
    }

    // ------------------------------------------------------------------ cambio de clave

    private MockMvc mvcCuenta() {
        return MockMvcBuilders.standaloneSetup(new CuentaControlador(loginServicio))
                .setControllerAdvice(new ErroresControlador()).build();
    }

    private void cambiarClave(String actual, String nueva, String confirmacion, int estado, String mensaje)
            throws Exception {
        mvcCuenta().perform(post("/api/cuenta/cambiar-clave").session(sesion())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"claveActual\":\"" + actual + "\",\"claveNueva\":\"" + nueva
                                + "\",\"confirmacion\":\"" + confirmacion + "\"}"))
                .andExpect(status().is(estado))
                .andExpect(jsonPath("$.mensaje").value(mensaje));
    }

    @Test
    void cambiarClaveRechazaLosDatosInvalidos() throws Exception {
        conOpciones("CCP");

        cambiarClave("Equivocada1", "ClaveNueva2", "ClaveNueva2", 400, "La contraseña actual es incorrecta.");
        cambiarClave("ClaveActual1", "ClaveNueva2", "ClaveNueva3", 400,
                "La nueva contraseña y su confirmación no coinciden.");
        cambiarClave("ClaveActual1", "ClaveActual1", "ClaveActual1", 400,
                "La nueva contraseña debe ser distinta de la actual.");
        cambiarClave("ClaveActual1", "corta", "corta", 400, "Revise los campos obligatorios y sus longitudes.");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarClaveGuardaElHashNuevo() throws Exception {
        conOpciones("CCP");

        cambiarClave("ClaveActual1", "ClaveNueva2", "ClaveNueva2", 200, "Contraseña actualizada correctamente.");

        assertEquals(SeguridadUtil.sha256("ClaveNueva2"), usuario.getHashClave());
        assertTrue(usuario.getFechaModificacion() != null);
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void cambiarClaveSinCcpResponde403() throws Exception {
        conOpciones();

        cambiarClave("ClaveActual1", "ClaveNueva2", "ClaveNueva2", 403,
                "Su perfil no tiene asignada la opcion de cambiar contraseña.");
        verify(usuarioRepository, never()).save(any());
    }

    // ------------------------------------------------------------------ vistas

    private MockMvc mvcVistas() {
        InternalResourceViewResolver resolver = new InternalResourceViewResolver();
        resolver.setPrefix("/WEB-INF/jsp/");
        resolver.setSuffix(".jsp");
        return MockMvcBuilders.standaloneSetup(
                        new PerfilVistaControlador(loginServicio, perfilServicio),
                        new ReporteVistaControlador(loginServicio, departamentoServicio, cargoServicio),
                        new ModuloVistaControlador(loginServicio, sistemaRepository, usuarioRepository,
                                opcionRepository),
                        new CuentaControlador(loginServicio))
                .setControllerAdvice(new MenuDinamicoAdvice(new MenuDinamicoServicio(loginServicio)))
                .setViewResolvers(resolver)
                .build();
    }

    @Test
    void perfilesSeleccionaLaPrimeraPestanaPermitida() throws Exception {
        conOpciones("AOP");

        mvcVistas().perform(get("/perfiles").param("tab", "gestion").session(sesion()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("puedeGestionarPerfiles", false))
                .andExpect(model().attribute("puedeAsignarUsuarios", false))
                .andExpect(model().attribute("puedeAsignarOpciones", true))
                .andExpect(model().attribute("tabInicial", "#paneAccesos"))
                .andExpect(model().attribute("rutaActual", "/perfiles?tab=gestion"))
                .andExpect(model().attributeExists("menuUsuario"));
    }

    @Test
    void reportesSeleccionaElTipoPedidoSoloSiEstaPermitido() throws Exception {
        conOpciones("RCA", "RPE");

        mvcVistas().perform(get("/reportes").param("tipo", "personal").session(sesion()))
                .andExpect(model().attribute("tipoInicial", "personal"));
        mvcVistas().perform(get("/reportes").param("tipo", "departamentos").session(sesion()))
                .andExpect(model().attribute("puedeReporteDepartamentos", false))
                .andExpect(model().attribute("tipoInicial", "cargos"));
    }

    @Test
    void moduloUsuariosMuestraElCatalogoSinHashes() throws Exception {
        conOpciones("USU");
        org.mockito.Mockito.when(usuarioRepository.findAll()).thenReturn(List.of(usuario));

        var resultado = mvcVistas().perform(get("/modulo/USU").session(sesion()))
                .andExpect(view().name("modulo-info"))
                .andExpect(model().attributeExists("menuUsuario", "opcion", "columnasCatalogo"))
                .andReturn();

        @SuppressWarnings("unchecked")
        List<Map<String, String>> registros = (List<Map<String, String>>) resultado.getModelAndView()
                .getModel().get("registrosCatalogo");
        assertEquals("luis.mora", registros.get(0).get("Usuario"));
        assertFalse(registros.toString().contains(usuario.getHashClave()));
    }

    @Test
    void moduloSinPermisoRedirigeSinContaminarLaUrl() throws Exception {
        conOpciones("BCO");

        mvcVistas().perform(get("/modulo/USU").session(sesion()))
                .andExpect(redirectedUrl("/inicio?sinPermiso"));
    }
}
