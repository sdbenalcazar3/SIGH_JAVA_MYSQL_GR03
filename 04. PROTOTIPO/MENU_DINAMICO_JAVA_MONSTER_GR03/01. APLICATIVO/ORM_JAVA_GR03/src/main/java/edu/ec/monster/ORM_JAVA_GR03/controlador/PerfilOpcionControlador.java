package edu.ec.monster.ORM_JAVA_GR03.controlador;

import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AccesosPerfilDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.GuardarAccesosRequest;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilOpcionServicio;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Accesos por perfil (SEOXP_OPCPER). Protegido por SesionInterceptor (opcion PER).
 *   GET /api/perfiles/{codigo}/opciones   catalogo de opciones activas con su asignacion
 *   PUT /api/perfiles/{codigo}/opciones   guardar en bloque (ADM e inactivos: 400)
 * El usuario en sesion queda como SEUSU_CODIGO de las filas nuevas.
 */
@RestController
@RequestMapping("/api/perfiles/{codigo}/opciones")
public class PerfilOpcionControlador {

    private final PerfilOpcionServicio servicio;

    public PerfilOpcionControlador(PerfilOpcionServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public AccesosPerfilDto listar(@PathVariable String codigo) {
        return servicio.listar(codigo);
    }

    @PutMapping
    public AccesosPerfilDto guardar(@PathVariable String codigo,
            @Valid @RequestBody GuardarAccesosRequest solicitud, HttpSession session) {
        String usuario = session == null ? null
                : (String) session.getAttribute(SesionInterceptor.ATRIBUTO_USUARIO);
        return servicio.guardar(codigo, solicitud, usuario);
    }

    /** Regla de negocio incumplida: 400 {"mensaje": "..."}. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> reglaDeNegocio(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("mensaje", ex.getMessage()));
    }
}
