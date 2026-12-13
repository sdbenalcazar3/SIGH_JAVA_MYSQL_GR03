package edu.ec.monster.ORM_JAVA_GR03.dto.perfil;

/** Fila de la gestion de perfiles: datos de SEPER_PERFIL, usuarios y opciones con asignacion vigente. */
public record PerfilResumen(
        String codigo,
        String nombre,
        String descripcion,
        String observaciones,
        boolean activo,
        long usuariosAsignados,
        long opcionesAsignadas,
        boolean protegido
) {}
