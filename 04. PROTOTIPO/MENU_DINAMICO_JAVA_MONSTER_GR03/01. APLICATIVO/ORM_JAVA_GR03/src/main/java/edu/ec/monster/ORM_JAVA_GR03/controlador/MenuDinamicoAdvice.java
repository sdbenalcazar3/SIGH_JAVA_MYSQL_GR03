package edu.ec.monster.ORM_JAVA_GR03.controlador;

import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.MenuDinamicoServicio;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Set;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Inyecta {@code menuUsuario} y {@code rutaActual} en las vistas MVC protegidas. */
@ControllerAdvice(assignableTypes = {
    LoginControlador.class,
    CargoVistaControlador.class,
    EmpleadoVistaControlador.class,
    ReporteVistaControlador.class,
    PerfilVistaControlador.class,
    CuentaControlador.class,
    ModuloVistaControlador.class
})
public class MenuDinamicoAdvice {

    /** Unicos parametros que distinguen items del menu; el resto de la query se descarta. */
    private static final Set<String> TABS = Set.of("gestion", "asignacion", "accesos");
    private static final Set<String> TIPOS = Set.of("departamentos", "cargos", "personal");

    private final MenuDinamicoServicio menuServicio;

    public MenuDinamicoAdvice(MenuDinamicoServicio menuServicio) {
        this.menuServicio = menuServicio;
    }

    @ModelAttribute
    public void agregarMenu(HttpServletRequest request, Model model) {
        HttpSession session = request.getSession(false);
        String codigoUsuario = session == null
                ? null
                : (String) session.getAttribute(SesionInterceptor.ATRIBUTO_USUARIO);
        // Solo las paginas (GET) pintan la barra; las llamadas /api/ no la necesitan.
        if (codigoUsuario == null || !"GET".equals(request.getMethod())) {
            return;
        }
        model.addAttribute("menuUsuario", menuServicio.construir(codigoUsuario));
        model.addAttribute("rutaActual", rutaActual(request));
    }

    private String rutaActual(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        String tab = request.getParameter("tab");
        if ("/perfiles".equals(ruta) && tab != null && TABS.contains(tab)) {
            return ruta + "?tab=" + tab;
        }
        String tipo = request.getParameter("tipo");
        if ("/reportes".equals(ruta) && tipo != null && TIPOS.contains(tipo)) {
            return ruta + "?tipo=" + tipo;
        }
        return ruta;
    }
}
