package edu.ec.monster.ORM_JAVA_GR03;

import edu.ec.monster.ORM_JAVA_GR03.controlador.ErroresControlador;
import edu.ec.monster.ORM_JAVA_GR03.controlador.PerfilOpcionControlador;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AccesosPerfilDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.GuardarAccesosRequest;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.OpcionAccesoDto;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilOpcionServicio;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** API /api/perfiles/{codigo}/opciones con MockMvc standalone, incluida la proteccion por opcion PER. */
@ExtendWith(MockitoExtension.class)
class PerfilOpcionControladorTest {

    private static final String RUTA = "/api/perfiles/ENF/opciones";

    @Mock private PerfilOpcionServicio servicio;
    @Mock private LoginServicio loginServicio;

    private MockMvc mvc;

    @BeforeEach
    void configurar() {
        mvc = MockMvcBuilders.standaloneSetup(new PerfilOpcionControlador(servicio))
                .setControllerAdvice(new ErroresControlador()).build();
    }

    private static MockHttpSession sesion(String codigo) {
        MockHttpSession s = new MockHttpSession();
        s.setAttribute(SesionInterceptor.ATRIBUTO_USUARIO, codigo);
        return s;
    }

    private static AccesosPerfilDto accesos() {
        return new AccesosPerfilDto("ENF", "Enfermería", true, false, List.of(new OpcionAccesoDto(
                "CAR", "Cargos", "Personal", "Mantenimiento", null, "SG", "Seguridad", true, null, "Turno")));
    }

    @Test
    void getDevuelveElContratoJson() throws Exception {
        when(servicio.listar("ENF")).thenReturn(accesos());

        mvc.perform(get(RUTA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoPerfil").value("ENF"))
                .andExpect(jsonPath("$.nombrePerfil").value("Enfermería"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.protegido").value(false))
                .andExpect(jsonPath("$.opciones[0].codigoOpcion").value("CAR"))
                .andExpect(jsonPath("$.opciones[0].nombreSistema").value("Seguridad"))
                .andExpect(jsonPath("$.opciones[0].asignada").value(true))
                .andExpect(jsonPath("$.opciones[0].ambito").value("Turno"));
    }

    @Test
    void getPerfilInexistenteResponde404() throws Exception {
        when(servicio.listar("XXX"))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "El perfil XXX no existe."));

        mvc.perform(get("/api/perfiles/XXX/opciones"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("El perfil XXX no existe."));
    }

    @Test
    void putEntregaAlServicioElCuerpoYElUsuarioEnSesion() throws Exception {
        when(servicio.guardar(eq("ENF"), eq(new GuardarAccesosRequest(List.of("CAR"), "Turno")), eq("U00001")))
                .thenReturn(accesos());

        mvc.perform(put(RUTA).session(sesion("U00001")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigosOpcion\":[\"CAR\"],\"ambito\":\"Turno\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.opciones[0].asignada").value(true));
    }

    @Test
    void putAceptaLaListaVacia() throws Exception {
        when(servicio.guardar(eq("ENF"), eq(new GuardarAccesosRequest(List.of(), null)), eq("U00001")))
                .thenReturn(accesos());

        mvc.perform(put(RUTA).session(sesion("U00001")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigosOpcion\":[]}"))
                .andExpect(status().isOk());
    }

    @Test
    void putReglaDeNegocioResponde400ConMensaje() throws Exception {
        String mensaje = "No se pueden modificar los accesos del perfil ADM: es un perfil protegido del sistema.";
        when(servicio.guardar(eq("ADM"), any(GuardarAccesosRequest.class), eq("U00001")))
                .thenThrow(new IllegalArgumentException(mensaje));

        mvc.perform(put("/api/perfiles/ADM/opciones").session(sesion("U00001"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"codigosOpcion\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(mensaje));
    }

    @Test
    void putSinListaOConAmbitoLargoResponde400SinLlamarAlServicio() throws Exception {
        String ambitoLargo = "x".repeat(256);
        for (String cuerpo : new String[] {"{}", "{\"codigosOpcion\":null}",
                "{\"codigosOpcion\":[],\"ambito\":\"" + ambitoLargo + "\"}"}) {
            mvc.perform(put(RUTA).session(sesion("U00001")).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(servicio);
    }

    // ------------------------------------------------------------------ interceptor

    private MockMvc mvcConInterceptor() {
        return MockMvcBuilders.standaloneSetup(new PerfilOpcionControlador(servicio))
                .addInterceptors(new SesionInterceptor(loginServicio)).build();
    }

    @Test
    void sinSesionResponde401() throws Exception {
        MockMvc conInterceptor = mvcConInterceptor();

        conInterceptor.perform(get(RUTA)).andExpect(status().isUnauthorized());
        conInterceptor.perform(put(RUTA).contentType(MediaType.APPLICATION_JSON).content("{\"codigosOpcion\":[]}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(servicio);
    }

    /** Spring enruta por segmentos decodificados y sin ";": el permiso debe evaluarse sobre lo mismo. */
    @Test
    void sinOpcionPerNoSeEvadeCodificandoLaRuta() throws Exception {
        when(loginServicio.tieneOpcion("U00002", "PER")).thenReturn(false);
        MockMvc conInterceptor = mvcConInterceptor();

        for (String ruta : new String[] {"/api/%70erfiles/ENF/opciones", "/api/perfiles;x=1/ENF/opciones",
                "/api;x/perfiles/ENF/opciones", "/%61pi/perfiles/ENF/opciones"}) {
            conInterceptor.perform(get(URI.create(ruta)).session(sesion("U00002")))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(servicio);
    }

    @Test
    void sinOpcionPerResponde403() throws Exception {
        when(loginServicio.tieneOpcion("U00002", "PER")).thenReturn(false);
        MockMvc conInterceptor = mvcConInterceptor();

        conInterceptor.perform(get(RUTA).session(sesion("U00002"))).andExpect(status().isForbidden());
        conInterceptor.perform(put(RUTA).session(sesion("U00002"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"codigosOpcion\":[]}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(servicio);
    }
}
