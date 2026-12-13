package edu.ec.monster.ORM_JAVA_GR03.dto.perfil;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST/PUT /api/perfiles. El codigo lo genera el servidor (P01..P99). */
public record PerfilGuardarRequest(
        @NotBlank @Size(max = 100) String nombre,
        @Size(max = 500) String descripcion,
        @Size(max = 5000) String observaciones
) {}
