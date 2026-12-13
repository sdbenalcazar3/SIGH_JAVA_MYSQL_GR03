package edu.ec.monster.ORM_JAVA_GR03.controlador;

import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilServicio;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador MVC para la vista protegida /WEB-INF/jsp/perfiles.jsp (opcion PER).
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
    public String mostrarPerfiles(HttpSession session, Model model) {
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
        if (!loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_PERFILES)) {
            return "redirect:/inicio?sinPermiso";
        }

        model.addAttribute("usuario", usuario);
        model.addAttribute("persona", usuario.getPersona());
        model.addAttribute("puedeGestionarPerfiles", true);
        model.addAttribute("listaPerfiles", perfilServicio.listar(null));
        return "perfiles";
    }
}
