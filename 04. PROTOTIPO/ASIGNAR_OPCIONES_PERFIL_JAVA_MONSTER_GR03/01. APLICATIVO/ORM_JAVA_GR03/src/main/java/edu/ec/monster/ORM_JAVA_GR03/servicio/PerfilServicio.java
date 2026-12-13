package edu.ec.monster.ORM_JAVA_GR03.servicio;

import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.PerfilGuardarRequest;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.PerfilResumen;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Estado;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Perfil;
import edu.ec.monster.ORM_JAVA_GR03.repository.EstadoRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.OpcPerRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.PerfilRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuPerRepository;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Gestion de perfiles (SEPER_PERFIL). Los errores de negocio se lanzan como IllegalArgumentException
 * (el controlador los responde 400 con {"mensaje": ...}); un perfil inexistente responde 404.
 */
@Service
public class PerfilServicio {

    /** Perfil protegido: no se edita ni se elimina. */
    public static final String CODIGO_PERFIL_ADMIN = "ADM";
    public static final String ESTADO_ACTIVO = "A";
    public static final String ESTADO_INACTIVO = "I";

    private static final Pattern CODIGO_CORRELATIVO = Pattern.compile("^P(\\d{2})$");
    private static final int MAXIMO_CORRELATIVO = 99;

    private final PerfilRepository repository;
    private final UsuPerRepository usuPerRepository;
    private final EstadoRepository estadoRepository;
    private final OpcPerRepository opcPerRepository;

    public PerfilServicio(PerfilRepository repository, UsuPerRepository usuPerRepository,
            EstadoRepository estadoRepository, OpcPerRepository opcPerRepository) {
        this.repository = repository;
        this.usuPerRepository = usuPerRepository;
        this.estadoRepository = estadoRepository;
        this.opcPerRepository = opcPerRepository;
    }

    /** Perfiles ordenados por codigo; {@code activo} nulo no filtra. */
    @Transactional(readOnly = true)
    public List<PerfilResumen> listar(Boolean activo) {
        List<Perfil> perfiles = activo == null
                ? repository.findAllByOrderByCodigoPerfilAsc()
                : repository.findByActivoOrderByCodigoPerfilAsc(activo);
        Map<String, Long> usuarios = totalesPorPerfil(usuPerRepository.contarVigentesPorPerfil());
        Map<String, Long> opciones = totalesPorPerfil(opcPerRepository.contarOpcionesVigentesPorPerfil());
        return perfiles.stream()
                .map(p -> resumir(p, usuarios.getOrDefault(p.getCodigoPerfil(), 0L),
                        opciones.getOrDefault(p.getCodigoPerfil(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public PerfilResumen obtener(String codigo) {
        Perfil perfil = buscar(codigo);
        return resumir(perfil);
    }

    /** Perfil existente o 404. El codigo se normaliza (trim + mayusculas). */
    @Transactional(readOnly = true)
    public Perfil buscar(String codigo) {
        String normalizado = normalizarCodigo(codigo);
        return repository.findById(normalizado).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El perfil " + normalizado + " no existe."));
    }

    @Transactional
    public PerfilResumen crear(PerfilGuardarRequest solicitud) {
        String nombre = normalizarNombre(solicitud.nombre());
        String codigo = generarSiguienteCodigo();
        validarNombreUnico(nombre, codigo);

        Perfil perfil = new Perfil();
        perfil.setCodigoPerfil(codigo);
        perfil.setNombre(nombre);
        perfil.setDescripcion(textoOpcional(solicitud.descripcion()));
        perfil.setObservaciones(textoOpcional(solicitud.observaciones()));
        perfil.setActivo(true);
        perfil.setEstado(estado(ESTADO_ACTIVO));
        return resumir(repository.saveAndFlush(perfil), 0L, 0L);
    }

    @Transactional
    public PerfilResumen actualizar(String codigo, PerfilGuardarRequest solicitud) {
        Perfil perfil = buscar(codigo);
        rechazarSiProtegido(perfil.getCodigoPerfil(), "No se puede editar el perfil " + CODIGO_PERFIL_ADMIN
                + ": es un perfil protegido del sistema.");
        String nombre = normalizarNombre(solicitud.nombre());
        validarNombreUnico(nombre, perfil.getCodigoPerfil());

        perfil.setNombre(nombre);
        perfil.setDescripcion(textoOpcional(solicitud.descripcion()));
        perfil.setObservaciones(textoOpcional(solicitud.observaciones()));
        Perfil guardado = repository.saveAndFlush(perfil);
        return resumir(guardado);
    }

    /** "Eliminar" es una desactivacion logica: SEPER_ACTIVO = 0 y SEEST_CODIGO = 'I'. */
    @Transactional
    public void desactivar(String codigo) {
        Perfil perfil = buscar(codigo);
        rechazarSiProtegido(perfil.getCodigoPerfil(), "No se puede eliminar el perfil " + CODIGO_PERFIL_ADMIN
                + ": es un perfil protegido del sistema.");
        if (usuPerRepository.contarVigentes(perfil.getCodigoPerfil()) > 0) {
            throw new IllegalArgumentException("No se puede eliminar un perfil con usuarios asignados");
        }
        perfil.setActivo(false);
        perfil.setEstado(estado(ESTADO_INACTIVO));
        repository.saveAndFlush(perfil);
    }

    /**
     * Siguiente codigo Pxx: maximo + 1 mientras el maximo sea menor que 99; si ya existe P99,
     * el primer hueco libre de P01..P99. Con los 99 codigos ocupados responde 409.
     */
    @Transactional(readOnly = true)
    public String generarSiguienteCodigo() {
        Set<Integer> usados = new LinkedHashSet<>();
        for (String codigo : repository.codigosCorrelativos()) {
            var coincidencia = CODIGO_CORRELATIVO.matcher(codigo == null ? "" : codigo.toUpperCase(Locale.ROOT));
            if (coincidencia.matches()) {
                usados.add(Integer.parseInt(coincidencia.group(1)));
            }
        }
        int maximo = usados.stream().mapToInt(Integer::intValue).max().orElse(0);
        if (maximo < MAXIMO_CORRELATIVO) {
            return String.format("P%02d", maximo + 1);
        }
        for (int numero = 1; numero <= MAXIMO_CORRELATIVO; numero++) {
            if (!usados.contains(numero)) {
                return String.format("P%02d", numero);
            }
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "No hay codigos disponibles: el rango P01..P99 esta completo.");
    }

    public static boolean esProtegido(String codigoPerfil) {
        return CODIGO_PERFIL_ADMIN.equalsIgnoreCase(codigoPerfil);
    }

    /** Convierte pares [codigoPerfil, total] en un mapa. */
    private Map<String, Long> totalesPorPerfil(List<Object[]> filas) {
        Map<String, Long> totales = new HashMap<>();
        for (Object[] fila : filas) {
            totales.put((String) fila[0], ((Number) fila[1]).longValue());
        }
        return totales;
    }

    private PerfilResumen resumir(Perfil perfil) {
        return resumir(perfil, usuPerRepository.contarVigentes(perfil.getCodigoPerfil()),
                opcPerRepository.contarOpcionesVigentes(perfil.getCodigoPerfil()));
    }

    private PerfilResumen resumir(Perfil perfil, long usuariosAsignados, long opcionesAsignadas) {
        return new PerfilResumen(perfil.getCodigoPerfil(), perfil.getNombre(), perfil.getDescripcion(),
                perfil.getObservaciones(), Boolean.TRUE.equals(perfil.getActivo()), usuariosAsignados,
                opcionesAsignadas, esProtegido(perfil.getCodigoPerfil()));
    }

    private void rechazarSiProtegido(String codigoPerfil, String mensaje) {
        if (esProtegido(codigoPerfil)) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    private Estado estado(String codigo) {
        return estadoRepository.findById(codigo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.CONFLICT, "No existe el estado " + codigo + " en SEEST_ESTADO."));
    }

    private void validarNombreUnico(String nombre, String codigoPropio) {
        if (repository.existsByNombreIgnoreCaseAndCodigoPerfilNot(nombre, codigoPropio)) {
            throw new IllegalArgumentException("Ya existe un perfil con ese nombre.");
        }
    }

    /** Recorta y colapsa espacios; el nombre es obligatorio y de maximo 100 caracteres. */
    private String normalizarNombre(String nombre) {
        String limpio = nombre == null ? "" : nombre.trim().replaceAll("\\s+", " ");
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El nombre del perfil es obligatorio.");
        }
        if (limpio.length() > 100) {
            throw new IllegalArgumentException("El nombre no puede superar los 100 caracteres.");
        }
        return limpio;
    }

    private String textoOpcional(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private String normalizarCodigo(String codigo) {
        return codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
    }
}
