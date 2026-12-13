package edu.ec.monster.ORM_JAVA_GR03.controlador;

import edu.ec.monster.ORM_JAVA_GR03.dto.cuenta.CambiarClaveRequest;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

/** Cambio de contraseña del usuario en sesion (opcion CCP). */
@Controller
public class CuentaControlador {

    private final LoginServicio loginServicio;

    public CuentaControlador(LoginServicio loginServicio) {
        this.loginServicio = loginServicio;
    }

    @GetMapping("/cuenta/cambiar-clave")
    public String mostrarCambiarClave(HttpSession session, Model model) {
        String codigoUsuario = codigoEnSesion(session);
        Usuario usuario = loginServicio.buscarPorCodigo(codigoUsuario).orElse(null);
        if (usuario == null) {
            if (session != null) {
                session.invalidate();
            }
            return "redirect:/login?expirada";
        }
        if (!loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_CAMBIAR_CLAVE)) {
            return "redirect:/inicio?sinPermiso";
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("persona", usuario.getPersona());
        return "cambiar-clave";
    }

    @PostMapping("/api/cuenta/cambiar-clave")
    @ResponseBody
    public Map<String, String> cambiarClave(@Valid @RequestBody CambiarClaveRequest solicitud, HttpSession session) {
        String codigoUsuario = codigoEnSesion(session);
        if (codigoUsuario == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesion.");
        }
        if (!loginServicio.tieneOpcion(codigoUsuario, LoginServicio.OPCION_CAMBIAR_CLAVE)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Su perfil no tiene asignada la opcion de cambiar contraseña.");
        }
        loginServicio.cambiarClave(codigoUsuario, solicitud);
        return Map.of("mensaje", "Contraseña actualizada correctamente.");
    }

    private String codigoEnSesion(HttpSession session) {
        return session == null ? null : (String) session.getAttribute(SesionInterceptor.ATRIBUTO_USUARIO);
    }
}
