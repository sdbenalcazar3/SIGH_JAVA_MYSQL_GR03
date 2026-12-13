package edu.ec.monster.ORM_JAVA_GR03.dto.menu;

/** Enlace del menu. La ruta es relativa, sin contextPath. */
public record MenuItemDto(
        String codigoOpcion,
        String nombre,
        String descripcion,
        String ruta,
        String icono,
        boolean implementada) {}
