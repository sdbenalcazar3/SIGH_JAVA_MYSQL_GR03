package edu.ec.monster.ORM_JAVA_GR03.seguridad;

import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Controla el acceso a las rutas privadas:
 * - Sin sesion: las paginas redirigen a /login y la API responde 401.
 * - Con sesion y sin la opcion: las paginas redirigen a /inicio?sinPermiso y la API responde 403.
 * La opcion exigida depende de la ruta y del metodo HTTP (ver {@code requisito}). /inicio solo exige sesion.
 */
@Component
public class SesionInterceptor implements HandlerInterceptor {

    public static final String ATRIBUTO_USUARIO = "codigoUsuario";

    private final LoginServicio loginServicio;

    public SesionInterceptor(LoginServicio loginServicio) {
        this.loginServicio = loginServicio;
    }

    /** Basta con una de las opciones; {@code area} solo se usa en el mensaje. */
    private record Requisito(String area, String... opciones) {}

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        HttpSession sesion = request.getSession(false);
        String codigoUsuario = sesion == null ? null : (String) sesion.getAttribute(ATRIBUTO_USUARIO);
        List<String> segmentos = segmentosResueltos(request);
        boolean esApi = !segmentos.isEmpty() && segmentos.get(0).equals("api");

        if (codigoUsuario == null) {
            if (esApi) {
                responderJson(response, HttpServletResponse.SC_UNAUTHORIZED, "Debe iniciar sesion.");
            } else {
                response.sendRedirect(request.getContextPath() + "/login?expirada");
            }
            return false;
        }

        List<String> ruta = esApi ? segmentos.subList(1, segmentos.size()) : segmentos;
        Requisito requisito = requisito(esApi, ruta, esLectura(request.getMethod()));
        if (requisito == null || permitido(codigoUsuario, requisito.opciones())) {
            return true;
        }
        if (esApi) {
            responderJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "Su perfil no tiene asignada la opcion de " + requisito.area() + ".");
        } else {
            response.sendRedirect(request.getContextPath() + "/inicio?sinPermiso");
        }
        return false;
    }

    private boolean permitido(String codigoUsuario, String[] opciones) {
        return opciones.length == 1
                ? loginServicio.tieneOpcion(codigoUsuario, opciones[0])
                : loginServicio.tieneAlgunaOpcion(codigoUsuario, opciones);
    }

    /** Opcion exigida por la ruta (sin el prefijo api), o {@code null} si basta con la sesion. */
    private Requisito requisito(boolean esApi, List<String> ruta, boolean lectura) {
        if (ruta.isEmpty()) {
            return null;
        }
        String detalle = ruta.size() > 1 ? ruta.get(1) : null;

        return switch (ruta.get(0)) {
            case "departamentos" -> esApi
                    ? new Requisito("departamentos", LoginServicio.OPCION_DEPARTAMENTOS) : null;
            case "cargos" -> new Requisito("cargos", LoginServicio.OPCION_CARGOS);
            case "empleados" -> new Requisito("empleados", LoginServicio.OPCION_EMPLEADOS);
            case "reportes" -> requisitoReportes(esApi ? detalle : null);
            case "perfiles" -> requisitoPerfiles(esApi, ruta, lectura);
            case "usuarios", "opciones" -> !esApi ? null
                    : lectura ? cualquieraDeSeguridad()
                    : new Requisito("perfiles", LoginServicio.OPCION_PERFILES);
            case "sistemas", "estados", "estados-civiles", "generos" -> !esApi || lectura ? null
                    : new Requisito("perfiles", LoginServicio.OPCION_PERFILES);
            case "cuenta" -> new Requisito("cambiar contraseña", LoginServicio.OPCION_CAMBIAR_CLAVE);
            case "modulo" -> !esApi && detalle != null ? new Requisito("este modulo", detalle) : null;
            default -> null;
        };
    }

    /** Cada descarga exige su reporte; la vista y el resumen aceptan cualquiera. REP respalda a todos. */
    private Requisito requisitoReportes(String reporte) {
        String rep = LoginServicio.OPCION_REPORTES;
        return switch (reporte == null ? "" : reporte) {
            case "departamentos" -> new Requisito("reportes", LoginServicio.OPCION_REPORTE_DEPARTAMENTOS, rep);
            case "cargos" -> new Requisito("reportes", LoginServicio.OPCION_REPORTE_CARGOS, rep);
            case "personal" -> new Requisito("reportes", LoginServicio.OPCION_REPORTE_PERSONAL, rep);
            default -> new Requisito("reportes", LoginServicio.OPCION_REPORTE_DEPARTAMENTOS,
                    LoginServicio.OPCION_REPORTE_CARGOS, LoginServicio.OPCION_REPORTE_PERSONAL, rep);
        };
    }

    /** ruta = perfiles[/{codigo}[/usuarios|opciones/...]] */
    private Requisito requisitoPerfiles(boolean esApi, List<String> ruta, boolean lectura) {
        if (!esApi) {
            return cualquieraDeSeguridad();
        }
        String subrecurso = ruta.size() > 2 ? ruta.get(2) : "";
        if (subrecurso.equals("usuarios")) {
            return new Requisito("asignar usuarios", LoginServicio.OPCION_ASIGNAR_USUARIOS);
        }
        if (subrecurso.equals("opciones")) {
            return new Requisito("asignar opciones", LoginServicio.OPCION_ASIGNAR_OPCIONES);
        }
        return lectura ? cualquieraDeSeguridad() : new Requisito("perfiles", LoginServicio.OPCION_PERFILES);
    }

    private Requisito cualquieraDeSeguridad() {
        return new Requisito("perfiles", LoginServicio.OPCION_PERFILES,
                LoginServicio.OPCION_ASIGNAR_USUARIOS, LoginServicio.OPCION_ASIGNAR_OPCIONES);
    }

    private boolean esLectura(String metodo) {
        return "GET".equals(metodo) || "HEAD".equals(metodo) || "OPTIONS".equals(metodo);
    }

    /**
     * Segmentos tal como Spring enruta: decodificados y sin parametros ";". Comparar la URI cruda
     * permitiria evadir el permiso con /api/%70erfiles o /api/perfiles;x.
     */
    private List<String> segmentosResueltos(HttpServletRequest request) {
        String uri = request.getRequestURI().substring(request.getContextPath().length());
        List<String> segmentos = new ArrayList<>();
        for (PathContainer.Element elemento : PathContainer.parsePath(uri).elements()) {
            if (elemento instanceof PathContainer.PathSegment segmento) {
                segmentos.add(segmento.valueToMatch());
            }
        }
        return segmentos;
    }

    private void responderJson(HttpServletResponse response, int estado, String mensaje) throws IOException {
        response.setStatus(estado);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"mensaje\":\"" + mensaje + "\"}");
    }
}
