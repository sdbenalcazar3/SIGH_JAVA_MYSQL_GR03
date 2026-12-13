package edu.ec.monster.ORM_JAVA_GR03.dto.perfil;

import java.util.List;

/** Accesos de un perfil: catalogo completo de opciones activas con su marca de asignacion. */
public record AccesosPerfilDto(
        String codigoPerfil,
        String nombrePerfil,
        boolean activo,
        boolean protegido,
        List<OpcionAccesoDto> opciones
) {}
