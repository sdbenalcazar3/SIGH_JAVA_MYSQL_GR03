package edu.ec.monster.ORM_JAVA_GR03.dto.perfil;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Cuerpo de POST /api/perfiles/{codigo}/usuarios. El ambito es opcional (SEUXP_AMBITO es obligatorio en BD). */
public record AsignarUsuariosRequest(
        @NotEmpty List<String> codigosUsuario,
        @Size(max = 255) String ambito
) {}
