package edu.ec.monster.ORM_JAVA_GR03.seguridad;

import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Controla el acceso a las rutas privadas:
 * - Sin sesion: las paginas redirigen a /login y la API responde 401.
 * - /api/departamentos requiere la opcion DEP en alguno de los perfiles vigentes (403).
 * - /cargos requiere la opcion CAR (si falta redirige a /inicio?sinPermiso) y /api/cargos/** responde 403.
 * - /empleados requiere la opcion EMP (si falta redirige a /inicio?sinPermiso) y /api/empleados/** responde 403.
 * - /perfiles requiere la opcion PER (si falta redirige a /inicio?sinPermiso); /api/perfiles/**, /api/usuarios/**
 *   y /api/opciones/** (CRUD generico de seguridad) responden 403 sin PER.
 */
@Component
public class SesionInterceptor implements HandlerInterceptor {

    public static final String ATRIBUTO_USUARIO = "codigoUsuario";

    private final LoginServicio loginServicio;

    public SesionInterceptor(LoginServicio loginServicio) {
        this.loginServicio = loginServicio;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        HttpSession sesion = request.getSession(false);
        String codigoUsuario = sesion == null ? null : (String) sesion.getAttribute(ATRIBUTO_USUARIO);
        String ruta = rutaResuelta(request);
        boolean esApi = ruta.startsWith("/api/");

        if (codigoUsuario == null) {
            if (esApi) {
                responderJson(response, HttpServletResponse.SC_UNAUTHORIZED, "Debe iniciar sesion.");
            } else {
                response.sendRedirect(request.getContextPath() + "/login?expirada");
            }
            return false;
        }

        if (ruta.startsWith("/api/departamentos")
                && !loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_DEPARTAMENTOS)) {
            responderJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "Su perfil no tiene asignada la opcion de departamentos.");
            return false;
        }

        if (esRuta(ruta, "/api/cargos") && !loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_CARGOS)) {
            responderJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "Su perfil no tiene asignada la opcion de cargos.");
            return false;
        }
        if (esRuta(ruta, "/cargos") && !loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_CARGOS)) {
            response.sendRedirect(request.getContextPath() + "/inicio?sinPermiso");
            return false;
        }

        if (esRuta(ruta, "/api/empleados") && !loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_EMPLEADOS)) {
            responderJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "Su perfil no tiene asignada la opcion de empleados.");
            return false;
        }
        if (esRuta(ruta, "/empleados") && !loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_EMPLEADOS)) {
            response.sendRedirect(request.getContextPath() + "/inicio?sinPermiso");
            return false;
        }

        if (esRuta(ruta, "/api/reportes") && !loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_REPORTES)) {
            responderJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "Su perfil no tiene asignada la opcion de reportes.");
            return false;
        }
        if (esRuta(ruta, "/reportes") && !loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_REPORTES)) {
            response.sendRedirect(request.getContextPath() + "/inicio?sinPermiso");
            return false;
        }

        if ((esRuta(ruta, "/api/perfiles") || esRuta(ruta, "/api/usuarios") || esRuta(ruta, "/api/opciones"))
                && !loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_PERFILES)) {
            responderJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "Su perfil no tiene asignada la opcion de perfiles.");
            return false;
        }
        if (esRuta(ruta, "/perfiles") && !loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_PERFILES)) {
            response.sendRedirect(request.getContextPath() + "/inicio?sinPermiso");
            return false;
        }
        return true;
    }

    /**
     * Ruta tal como Spring la enruta: segmentos decodificados y sin parametros ";". Comparar la URI cruda
     * permitiria evadir el permiso con /api/%70erfiles o /api/perfiles;x.
     */
    private String rutaResuelta(HttpServletRequest request) {
        String uri = request.getRequestURI().substring(request.getContextPath().length());
        StringBuilder ruta = new StringBuilder();
        for (PathContainer.Element elemento : PathContainer.parsePath(uri).elements()) {
            ruta.append(elemento instanceof PathContainer.PathSegment segmento
                    ? segmento.valueToMatch() : elemento.value());
        }
        return ruta.toString();
    }

    /** Coincide con la ruta exacta o con una subruta (evita confundir /cargos con /cargosX). */
    private boolean esRuta(String ruta, String base) {
        return ruta.equals(base) || ruta.startsWith(base + "/");
    }

    private void responderJson(HttpServletResponse response, int estado, String mensaje) throws IOException {
        response.setStatus(estado);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"mensaje\":\"" + mensaje + "\"}");
    }
}
