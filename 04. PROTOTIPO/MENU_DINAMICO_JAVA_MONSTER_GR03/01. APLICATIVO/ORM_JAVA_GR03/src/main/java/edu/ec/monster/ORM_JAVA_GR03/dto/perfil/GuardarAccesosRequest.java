package edu.ec.monster.ORM_JAVA_GR03.dto.perfil;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Conjunto completo de opciones que debe quedar vigente en el perfil (lista vacia retira todas). */
public record GuardarAccesosRequest(
        @NotNull List<String> codigosOpcion,
        @Size(max = 255) String ambito
) {}
