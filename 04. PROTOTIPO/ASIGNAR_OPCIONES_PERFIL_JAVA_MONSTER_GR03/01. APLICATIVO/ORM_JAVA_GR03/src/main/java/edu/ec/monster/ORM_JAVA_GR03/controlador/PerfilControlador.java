package edu.ec.monster.ORM_JAVA_GR03.controlador;

import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.PerfilGuardarRequest;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.PerfilResumen;
import edu.ec.monster.ORM_JAVA_GR03.servicio.PerfilServicio;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Gestion de perfiles (SEPER_PERFIL). Protegido por SesionInterceptor: sin sesion 401, sin la opcion PER 403.
 *   GET    /api/perfiles?activo=   listar
 *   GET    /api/perfiles/{codigo}  buscar (404 si no existe)
 *   POST   /api/perfiles           crear (codigo generado P01..P99)
 *   PUT    /api/perfiles/{codigo}  actualizar (ADM protegido)
 *   DELETE /api/perfiles/{codigo}  desactivacion logica (ADM protegido, sin usuarios vigentes)
 */
@RestController
@RequestMapping("/api/perfiles")
public class PerfilControlador {

    private final PerfilServicio servicio;

    public PerfilControlador(PerfilServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<PerfilResumen> listar(@RequestParam(required = false) Boolean activo) {
        return servicio.listar(activo);
    }

    @GetMapping("/{codigo}")
    public PerfilResumen buscar(@PathVariable String codigo) {
        return servicio.obtener(codigo);
    }

    @PostMapping
    public ResponseEntity<PerfilResumen> crear(@Valid @RequestBody PerfilGuardarRequest solicitud) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(solicitud));
    }

    @PutMapping("/{codigo}")
    public PerfilResumen actualizar(@PathVariable String codigo, @Valid @RequestBody PerfilGuardarRequest solicitud) {
        return servicio.actualizar(codigo, solicitud);
    }

    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> eliminar(@PathVariable String codigo) {
        servicio.desactivar(codigo);
        return ResponseEntity.noContent().build();
    }

    /** Regla de negocio incumplida: 400 {"mensaje": "..."}. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> reglaDeNegocio(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("mensaje", ex.getMessage()));
    }
}
