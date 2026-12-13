package edu.ec.monster.ORM_JAVA_GR03.dto.cuenta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/cuenta/cambiar-clave. */
public record CambiarClaveRequest(
        @NotBlank String claveActual,
        @NotBlank @Size(min = 8, max = 64) String claveNueva,
        @NotBlank String confirmacion) {}
