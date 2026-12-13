package edu.ec.monster.ORM_JAVA_GR03.dto.perfil;

import java.util.List;

/** Estado del dual-list: usuarios con asignacion vigente al perfil y usuarios activos aun disponibles. */
public record AsignacionPerfilDto(List<UsuarioAsignableDto> asignados, List<UsuarioAsignableDto> disponibles) {}
