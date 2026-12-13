package edu.ec.monster.ORM_JAVA_GR03.dto.menu;

import java.util.List;

/** Primer nivel del menu (SEOPC_MODULO); solo se construye si tiene al menos un item. */
public record MenuModuloDto(String nombreModulo, String icono, List<MenuGrupoDto> grupos) {}
