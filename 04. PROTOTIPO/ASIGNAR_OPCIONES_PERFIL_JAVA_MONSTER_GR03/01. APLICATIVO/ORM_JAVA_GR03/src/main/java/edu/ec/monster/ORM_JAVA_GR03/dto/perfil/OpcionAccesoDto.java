package edu.ec.monster.ORM_JAVA_GR03.dto.perfil;

import java.time.LocalDateTime;

/** Opcion activa del catalogo con su estado de asignacion en un perfil. */
public record OpcionAccesoDto(
        String codigoOpcion,
        String nombre,
        String modulo,
        String operacion,
        String descripcion,
        String codigoSistema,
        String nombreSistema,
        boolean asignada,
        LocalDateTime fechaAsignacion,
        String ambito
) {}
