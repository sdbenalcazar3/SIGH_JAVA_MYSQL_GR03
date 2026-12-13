package edu.ec.monster.ORM_JAVA_GR03;

import edu.ec.monster.ORM_JAVA_GR03.dto.menu.MenuGrupoDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.menu.MenuItemDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.menu.MenuModuloDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.menu.MenuUsuarioDto;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Opcion;
import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.MenuDinamicoServicio;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** Jerarquia, orden y rutas del menu dinamico. */
@ExtendWith(MockitoExtension.class)
class MenuDinamicoServicioTest {

    private static final String TABLAS = "Adm. Tablas Básicas";
    private static final String HOSPITAL = "Gestión Hospitalaria";

    @Mock private LoginServicio loginServicio;
    @InjectMocks private MenuDinamicoServicio servicio;

    private static Opcion opcion(String codigo, String modulo, String operacion) {
        Opcion opcion = new Opcion();
        opcion.setCodigoOpcion(codigo);
        opcion.setNombre("Opcion " + codigo);
        opcion.setModulo(modulo);
        opcion.setOperacion(operacion);
        opcion.setActivo(true);
        return opcion;
    }

    private MenuUsuarioDto menu(Opcion... opciones) {
        when(loginServicio.opcionesPermitidas("U00001")).thenReturn(List.of(opciones));
        return servicio.construir("U00001");
    }

    private static List<String> nombres(MenuUsuarioDto menu) {
        return menu.modulos().stream().map(MenuModuloDto::nombreModulo).toList();
    }

    private static List<String> codigos(MenuGrupoDto grupo) {
        return grupo.items().stream().map(MenuItemDto::codigoOpcion).toList();
    }

    @Test
    void ordenaModulosOperacionesEItemsYDejaLoDesconocidoAlFinal() {
        MenuUsuarioDto menu = menu(
                opcion("ZZZ", "Zeta", "Otra"),
                opcion("AGE", HOSPITAL, TABLAS),
                opcion("AOP", "Seguridad", "Procesos"),
                opcion("CCP", "Seguridad", "Procesos"),
                opcion("AAA", "Atencion", "Consulta"),
                opcion("BCO", "Finanzas", TABLAS),
                opcion("RDP", "Personal", "Reportes"),
                opcion("EMP", "Personal", TABLAS),
                opcion("DEP", "Personal", TABLAS),
                opcion("CAR", "Personal", TABLAS));

        assertEquals(List.of("Personal", "Finanzas", "Seguridad", HOSPITAL, "Atencion", "Zeta"), nombres(menu));
        MenuModuloDto personal = menu.modulos().get(0);
        assertEquals(List.of(TABLAS, "Reportes"),
                personal.grupos().stream().map(MenuGrupoDto::nombreOperacion).toList());
        assertEquals(List.of("DEP", "CAR", "EMP"), codigos(personal.grupos().get(0)));
        assertEquals(List.of("CCP", "AOP"), codigos(menu.modulos().get(2).grupos().get(0)));
    }

    @Test
    void separaArchivoYResuelveRutasYBanderas() {
        MenuUsuarioDto menu = menu(
                opcion("EXP", "Archivo", "Procesos"),
                opcion("IMP", "Archivo", "Procesos"),
                opcion("AOP", "Seguridad", "Procesos"),
                opcion("BCO", "Finanzas", TABLAS));

        assertEquals(List.of("IMP", "EXP"),
                menu.opcionesArchivo().stream().map(MenuItemDto::codigoOpcion).toList());
        assertEquals(List.of("Finanzas", "Seguridad"), nombres(menu));
        MenuItemDto banco = menu.modulos().get(0).grupos().get(0).items().get(0);
        assertEquals("/modulo/BCO", banco.ruta());
        assertFalse(banco.implementada());
        MenuItemDto accesos = menu.modulos().get(1).grupos().get(0).items().get(0);
        assertEquals("/perfiles?tab=accesos", accesos.ruta());
        assertTrue(accesos.implementada());
    }

    @Test
    void perfilParcialSoloVeSuModuloYSubgrupo() {
        MenuUsuarioDto menu = menu(opcion("CAR", "Personal", TABLAS), opcion("EMP", "Personal", TABLAS));

        assertEquals(List.of("Personal"), nombres(menu));
        assertEquals(1, menu.modulos().get(0).grupos().size());
        assertTrue(menu.opcionesArchivo().isEmpty());
        assertEquals(Set.of("CAR", "EMP"), menu.codigosPermitidos());
    }

    @Test
    void sinOpcionesQuedaMenuVacio() {
        MenuUsuarioDto menu = menu();

        assertFalse(menu.tieneOpciones());
        assertTrue(menu.modulos().isEmpty());
        assertTrue(menu.opcionesArchivo().isEmpty());
        assertTrue(menu.codigosPermitidos().isEmpty());
    }

    @Test
    void repHistoricoSeMuestraComoLosTresReportesSinDuplicar() {
        MenuUsuarioDto menu = menu(opcion("REP", "Personal", "Reportes"), opcion("RCA", "Personal", "Reportes"));

        assertEquals(List.of("Personal"), nombres(menu));
        assertEquals(List.of("RDP", "RCA", "RPE"), codigos(menu.modulos().get(0).grupos().get(0)));
        assertEquals("Opcion RCA", menu.modulos().get(0).grupos().get(0).items().get(1).nombre());
        assertTrue(menu.codigosPermitidos().containsAll(Set.of("REP", "RDP", "RCA", "RPE")));
    }
}
