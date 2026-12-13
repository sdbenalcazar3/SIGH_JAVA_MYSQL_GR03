package edu.ec.monster.ORM_JAVA_GR03.dto.menu;

import java.util.List;

/** Segundo nivel del menu (SEOPC_OPERAC). */
public record MenuGrupoDto(String nombreOperacion, List<MenuItemDto> items) {}
