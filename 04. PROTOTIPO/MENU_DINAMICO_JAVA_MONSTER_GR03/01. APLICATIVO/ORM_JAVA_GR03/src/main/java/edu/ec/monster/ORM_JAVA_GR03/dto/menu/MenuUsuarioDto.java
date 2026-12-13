package edu.ec.monster.ORM_JAVA_GR03.dto.menu;

import java.util.List;
import java.util.Set;

/** Menu completo del usuario en sesion. */
public record MenuUsuarioDto(
        List<MenuItemDto> opcionesArchivo,
        List<MenuModuloDto> modulos,
        Set<String> codigosPermitidos,
        boolean tieneOpciones) {}
