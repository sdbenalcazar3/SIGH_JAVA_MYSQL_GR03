package edu.ec.monster.ORM_JAVA_GR03.controlador;

import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilServicio;
import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controlador MVC para la vista protegida /WEB-INF/jsp/perfiles.jsp (opciones PER, AUP y AOP).
 * Carga el listado inicial SSR de perfiles; la asignacion de usuarios se carga por /api/perfiles/{codigo}/usuarios.
 */
@Controller
public class PerfilVistaControlador {

    private final LoginServicio loginServicio;
    private final PerfilServicio perfilServicio;

    public PerfilVistaControlador(LoginServicio loginServicio, PerfilServicio perfilServicio) {
        this.loginServicio = loginServicio;
        this.perfilServicio = perfilServicio;
    }

    @GetMapping("/perfiles")
    public String mostrarPerfiles(@RequestParam(required = false) String tab, HttpSession session,
            Model model) {
        String codigoUsuario = session == null
                ? null
                : (String) session.getAttribute(SesionInterceptor.ATRIBUTO_USUARIO);
        Usuario usuario = codigoUsuario == null
                ? null
                : loginServicio.buscarPorCodigo(codigoUsuario).orElse(null);
        if (usuario == null) {
            if (session != null) {
                session.invalidate();
            }
            return "redirect:/login?expirada";
        }
        boolean gestionar = loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_PERFILES);
        boolean asignar = loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_ASIGNAR_USUARIOS);
        boolean accesos = loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_ASIGNAR_OPCIONES);
        Map<String, String> pestanas = new LinkedHashMap<>();
        if (gestionar) {
            pestanas.put("gestion", "#paneGestion");
        }
        if (asignar) {
            pestanas.put("asignacion", "#paneAsignacion");
        }
        if (accesos) {
            pestanas.put("accesos", "#paneAccesos");
        }
        if (pestanas.isEmpty()) {
            return "redirect:/inicio?sinPermiso";
        }

        model.addAttribute("usuario", usuario);
        model.addAttribute("persona", usuario.getPersona());
        model.addAttribute("puedeGestionarPerfiles", gestionar);
        model.addAttribute("puedeAsignarUsuarios", asignar);
        model.addAttribute("puedeAsignarOpciones", accesos);
        model.addAttribute("tabInicial", tab != null && pestanas.containsKey(tab)
                ? pestanas.get(tab) : pestanas.values().iterator().next());
        model.addAttribute("listaPerfiles", perfilServicio.listar(null));
        return "perfiles";
    }
}
