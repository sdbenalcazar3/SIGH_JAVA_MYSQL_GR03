package edu.ec.monster.ORM_JAVA_GR03.servicio;

import edu.ec.monster.ORM_JAVA_GR03.dto.menu.MenuGrupoDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.menu.MenuItemDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.menu.MenuModuloDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.menu.MenuUsuarioDto;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Opcion;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Arma la jerarquia modulo -> operacion -> opcion a partir de las opciones vigentes del usuario.
 * El orden de modulos, operaciones e items es fijo; lo desconocido va al final alfabeticamente.
 */
@Service
public class MenuDinamicoServicio {

    private static final String MODULO_ARCHIVO = "Archivo";
    private static final String SIN_CLASIFICAR = "Otros";

    private static final List<String> ORDEN_MODULOS = List.of(
            MODULO_ARCHIVO, "Personal", "Finanzas", "Seguridad", "Gestión Hospitalaria");
    private static final List<String> ORDEN_OPERACIONES = List.of("Adm. Tablas Básicas", "Procesos", "Reportes");
    private static final Map<String, String> ICONOS_MODULO = Map.of(
            "Personal", "bi-people",
            "Finanzas", "bi-cash-coin",
            "Seguridad", "bi-shield-lock",
            "Gestión Hospitalaria", "bi-hospital");

    /** Presentacion de cada opcion del catalogo oficial, en el orden en que se muestra. */
    private record Destino(int orden, String ruta, String icono, boolean implementada) {}

    private record Entrada(String modulo, String operacion, MenuItemDto item) {}

    private static final Map<String, Destino> DESTINOS = destinos();

    private final LoginServicio loginServicio;

    public MenuDinamicoServicio(LoginServicio loginServicio) {
        this.loginServicio = loginServicio;
    }

    public MenuUsuarioDto construir(String codigoUsuario) {
        Set<String> codigos = new LinkedHashSet<>();
        Map<String, Entrada> entradas = new LinkedHashMap<>();
        boolean conRespaldo = false;

        for (Opcion opcion : loginServicio.opcionesPermitidas(codigoUsuario)) {
            String codigo = opcion.getCodigoOpcion();
            codigos.add(codigo);
            if (LoginServicio.OPCION_REPORTES.equals(codigo)) {
                conRespaldo = true;
                continue;
            }
            entradas.put(codigo, new Entrada(texto(opcion.getModulo()), texto(opcion.getOperacion()),
                    item(codigo, opcion.getNombre(), opcion.getDescripcion())));
        }
        if (conRespaldo) {
            // El permiso historico REP se muestra como los tres reportes granulares.
            agregarReporte(codigos, entradas, LoginServicio.OPCION_REPORTE_DEPARTAMENTOS, "Reporte de Departamentos");
            agregarReporte(codigos, entradas, LoginServicio.OPCION_REPORTE_CARGOS, "Reporte de Cargos");
            agregarReporte(codigos, entradas, LoginServicio.OPCION_REPORTE_PERSONAL, "Reporte de Personal");
        }

        List<Entrada> ordenadas = entradas.values().stream()
                .sorted(Comparator.comparingInt((Entrada e) -> posicion(ORDEN_MODULOS, e.modulo()))
                        .thenComparing(Entrada::modulo)
                        .thenComparingInt(e -> posicion(ORDEN_OPERACIONES, e.operacion()))
                        .thenComparing(Entrada::operacion)
                        .thenComparingInt(e -> orden(e.item().codigoOpcion()))
                        .thenComparing(e -> e.item().nombre()))
                .toList();

        List<MenuItemDto> archivo = new ArrayList<>();
        Map<String, Map<String, List<MenuItemDto>>> arbol = new LinkedHashMap<>();
        for (Entrada entrada : ordenadas) {
            if (MODULO_ARCHIVO.equals(entrada.modulo())) {
                archivo.add(entrada.item());
            } else {
                arbol.computeIfAbsent(entrada.modulo(), m -> new LinkedHashMap<>())
                        .computeIfAbsent(entrada.operacion(), o -> new ArrayList<>())
                        .add(entrada.item());
            }
        }

        List<MenuModuloDto> modulos = arbol.entrySet().stream()
                .map(modulo -> new MenuModuloDto(
                        modulo.getKey(),
                        ICONOS_MODULO.getOrDefault(modulo.getKey(), "bi-folder2"),
                        modulo.getValue().entrySet().stream()
                                .map(grupo -> new MenuGrupoDto(grupo.getKey(), List.copyOf(grupo.getValue())))
                                .toList()))
                .toList();

        return new MenuUsuarioDto(List.copyOf(archivo), modulos,
                Collections.unmodifiableSet(codigos), !codigos.isEmpty());
    }

    private static void agregarReporte(Set<String> codigos, Map<String, Entrada> entradas,
            String codigo, String nombre) {
        codigos.add(codigo);
        entradas.putIfAbsent(codigo, new Entrada("Personal", "Reportes", item(codigo, nombre, nombre)));
    }

    private static MenuItemDto item(String codigo, String nombre, String descripcion) {
        Destino destino = DESTINOS.get(codigo);
        if (destino == null) {
            destino = new Destino(DESTINOS.size(), "/modulo/" + codigo, "bi-grid", false);
        }
        return new MenuItemDto(codigo, nombre == null ? codigo : nombre, descripcion,
                destino.ruta(), destino.icono(), destino.implementada());
    }

    private static int orden(String codigo) {
        Destino destino = DESTINOS.get(codigo);
        return destino == null ? DESTINOS.size() : destino.orden();
    }

    private static String texto(String valor) {
        return valor == null || valor.isBlank() ? SIN_CLASIFICAR : valor.trim();
    }

    private static int posicion(List<String> orden, String valor) {
        int indice = orden.indexOf(valor);
        return indice < 0 ? orden.size() : indice;
    }

    private static Map<String, Destino> destinos() {
        Map<String, Destino> mapa = new LinkedHashMap<>();
        informativa(mapa, "IMP", "bi-box-arrow-in-down");
        informativa(mapa, "EXP", "bi-box-arrow-up");
        real(mapa, "DEP", "/inicio#seccionDepartamentos", "bi-building");
        real(mapa, "CAR", "/cargos", "bi-briefcase");
        real(mapa, "EMP", "/empleados", "bi-person-vcard");
        real(mapa, "RDP", "/reportes?tipo=departamentos", "bi-file-earmark-bar-graph");
        real(mapa, "RCA", "/reportes?tipo=cargos", "bi-file-earmark-bar-graph");
        real(mapa, "RPE", "/reportes?tipo=personal", "bi-file-earmark-person");
        informativa(mapa, "BCO", "bi-bank");
        informativa(mapa, "PCU", "bi-credit-card");
        informativa(mapa, "PAC", "bi-person-heart");
        informativa(mapa, "RPA", "bi-cash-stack");
        informativa(mapa, "EFA", "bi-receipt");
        informativa(mapa, "RFI", "bi-graph-up");
        real(mapa, "SIS", "/modulo/SIS", "bi-pc-display");
        real(mapa, "USU", "/modulo/USU", "bi-people");
        real(mapa, "PER", "/perfiles?tab=gestion", "bi-person-badge");
        real(mapa, "OPC", "/modulo/OPC", "bi-list-check");
        real(mapa, "CCP", "/cuenta/cambiar-clave", "bi-key");
        real(mapa, "AUP", "/perfiles?tab=asignacion", "bi-person-plus");
        real(mapa, "AOP", "/perfiles?tab=accesos", "bi-diagram-3");
        informativa(mapa, "RSE", "bi-shield-check");
        informativa(mapa, "HOS", "bi-hospital");
        informativa(mapa, "ESP", "bi-heart-pulse");
        informativa(mapa, "AGE", "bi-calendar-week");
        informativa(mapa, "RGH", "bi-clipboard-data");
        return Collections.unmodifiableMap(mapa);
    }

    private static void real(Map<String, Destino> mapa, String codigo, String ruta, String icono) {
        mapa.put(codigo, new Destino(mapa.size(), ruta, icono, true));
    }

    private static void informativa(Map<String, Destino> mapa, String codigo, String icono) {
        mapa.put(codigo, new Destino(mapa.size(), "/modulo/" + codigo, icono, false));
    }
}
