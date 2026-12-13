package edu.ec.monster.ORM_JAVA_GR03.controlador;

import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AsignacionPerfilDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AsignarUsuariosRequest;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.UsuarioPerfilServicio;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Dual-list de asignacion de usuarios a un perfil (SEUXP_USUPER). Protegido por SesionInterceptor (opcion PER).
 *   GET    /api/perfiles/{codigo}/usuarios                    asignados y disponibles
 *   POST   /api/perfiles/{codigo}/usuarios                    asignar uno o varios usuarios
 *   DELETE /api/perfiles/{codigo}/usuarios/{codigoUsuario}    retiro logico
 * El usuario en sesion queda como SEUSU_CODIGO_ASIGNA.
 */
@RestController
@RequestMapping("/api/perfiles/{codigo}/usuarios")
public class UsuarioPerfilControlador {

    private final UsuarioPerfilServicio servicio;

    public UsuarioPerfilControlador(UsuarioPerfilServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public AsignacionPerfilDto listar(@PathVariable String codigo) {
        return servicio.listar(codigo);
    }

    @PostMapping
    public AsignacionPerfilDto asignar(@PathVariable String codigo,
            @Valid @RequestBody AsignarUsuariosRequest solicitud, HttpSession session) {
        return servicio.asignar(codigo, solicitud, usuarioEnSesion(session));
    }

    @DeleteMapping("/{codigoUsuario}")
    public AsignacionPerfilDto retirar(@PathVariable String codigo, @PathVariable String codigoUsuario,
            HttpSession session) {
        return servicio.retirar(codigo, codigoUsuario, usuarioEnSesion(session));
    }

    private String usuarioEnSesion(HttpSession session) {
        return session == null ? null : (String) session.getAttribute(SesionInterceptor.ATRIBUTO_USUARIO);
    }

    /** Regla de negocio incumplida: 400 {"mensaje": "..."}. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> reglaDeNegocio(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("mensaje", ex.getMessage()));
    }
}
