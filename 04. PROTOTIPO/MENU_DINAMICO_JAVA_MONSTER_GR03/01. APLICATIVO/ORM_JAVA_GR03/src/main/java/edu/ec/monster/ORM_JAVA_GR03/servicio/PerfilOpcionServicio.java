package edu.ec.monster.ORM_JAVA_GR03.servicio;

import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AccesosPerfilDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.GuardarAccesosRequest;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.OpcionAccesoDto;
import edu.ec.monster.ORM_JAVA_GR03.modelo.OpcPer;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Opcion;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Perfil;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.repository.OpcPerRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.OpcionRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
 * Accesos por perfil (SEOXP_OPCPER). El retiro es logico: la fila conserva SEOXP_HASTA y SEOXP_VIGENT = 0,
 * y reasignar crea una fila nueva para preservar el historial. El perfil ADM y los perfiles inactivos
 * son de solo lectura. Los errores de negocio son IllegalArgumentException (400); perfil inexistente 404.
 */
@Service
public class PerfilOpcionServicio {

    public static final String AMBITO_POR_DEFECTO = "Asignacion de accesos desde modulo de perfiles";

    private static final Pattern CODIGO_CORRELATIVO = Pattern.compile("^OPL(\\d{3})$");
    private static final int MAXIMO_CORRELATIVO = 999;

    private final OpcPerRepository opcPerRepository;
    private final OpcionRepository opcionRepository;
    private final UsuarioRepository usuarioRepository;
    private final PerfilServicio perfilServicio;

    public PerfilOpcionServicio(OpcPerRepository opcPerRepository, OpcionRepository opcionRepository,
            UsuarioRepository usuarioRepository, PerfilServicio perfilServicio) {
        this.opcPerRepository = opcPerRepository;
        this.opcionRepository = opcionRepository;
        this.usuarioRepository = usuarioRepository;
        this.perfilServicio = perfilServicio;
    }

    /** Todas las opciones activas, marcando las que el perfil tiene vigentes. */
    @Transactional(readOnly = true)
    public AccesosPerfilDto listar(String codigoPerfil) {
        Perfil perfil = perfilServicio.buscar(codigoPerfil);
        return construirDto(perfil, opcionRepository.listarActivas(),
                opcPerRepository.vigentesPorPerfil(perfil.getCodigoPerfil()));
    }

    /**
     * Deja vigentes exactamente las opciones solicitadas, en una sola transaccion. Todo el conjunto se
     * valida antes de modificar. Las vigentes que no vienen en la solicitud se retiran (incluidas las de
     * opciones ya inactivas) y solo las opciones sin permiso vigente generan una fila nueva.
     *
     * @param codigoSesion usuario en sesion; se guarda en SEUSU_CODIGO
     */
    @Transactional
    public AccesosPerfilDto guardar(String codigoPerfil, GuardarAccesosRequest solicitud, String codigoSesion) {
        Perfil perfil = perfilServicio.buscar(codigoPerfil);
        if (PerfilServicio.esProtegido(perfil.getCodigoPerfil())) {
            throw new IllegalArgumentException("No se pueden modificar los accesos del perfil "
                    + PerfilServicio.CODIGO_PERFIL_ADMIN + ": es un perfil protegido del sistema.");
        }
        if (!Boolean.TRUE.equals(perfil.getActivo())) {
            throw new IllegalArgumentException("No se pueden modificar los accesos de un perfil inactivo.");
        }
        Usuario concesor = usuarioEnSesion(codigoSesion);
        if (solicitud == null || solicitud.codigosOpcion() == null) {
            throw new IllegalArgumentException("Debe indicar la lista de opciones del perfil.");
        }

        List<Opcion> catalogo = opcionRepository.listarActivas();
        Map<String, Opcion> activas = new HashMap<>();
        for (Opcion opcion : catalogo) {
            activas.put(normalizar(opcion.getCodigoOpcion()), opcion);
        }
        Set<String> solicitadas = new LinkedHashSet<>();
        for (String codigo : solicitud.codigosOpcion()) {
            String normalizado = normalizar(codigo);
            if (!activas.containsKey(normalizado)) {
                throw new IllegalArgumentException("La opcion '" + normalizado + "' no existe o esta inactiva.");
            }
            solicitadas.add(normalizado);
        }

        List<OpcPer> retiradas = new ArrayList<>();
        List<OpcPer> conservadas = new ArrayList<>();
        Set<String> yaVigentes = new LinkedHashSet<>();
        for (OpcPer permiso : opcPerRepository.vigentesPorPerfil(perfil.getCodigoPerfil())) {
            String codigo = normalizar(permiso.getOpcion().getCodigoOpcion());
            if (solicitadas.contains(codigo)) {
                yaVigentes.add(codigo);
                conservadas.add(permiso);
            } else {
                retiradas.add(permiso);
            }
        }
        List<String> porAgregar = solicitadas.stream().filter(codigo -> !yaVigentes.contains(codigo)).toList();

        int siguiente = porAgregar.isEmpty() ? 0 : siguienteNumeroPermiso();
        if (!porAgregar.isEmpty() && siguiente + porAgregar.size() - 1 > MAXIMO_CORRELATIVO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No hay codigos de permiso disponibles (OPL001..OPL999).");
        }

        LocalDateTime ahora = LocalDateTime.now();
        for (OpcPer permiso : retiradas) {
            permiso.setVigente(false);
            permiso.setHasta(ahora);
        }
        if (!retiradas.isEmpty()) {
            opcPerRepository.saveAllAndFlush(retiradas);
        }

        String ambito = solicitud.ambito() == null || solicitud.ambito().isBlank()
                ? AMBITO_POR_DEFECTO : solicitud.ambito().trim();
        List<OpcPer> nuevas = new ArrayList<>();
        for (String codigo : porAgregar) {
            OpcPer permiso = new OpcPer();
            permiso.setCodigoPermiso(String.format("OPL%03d", siguiente++));
            permiso.setPerfil(perfil);
            permiso.setOpcion(activas.get(codigo));
            permiso.setConcedidoPor(concesor);
            permiso.setAmbito(ambito);
            permiso.setVigente(true);
            permiso.setDesde(ahora);
            permiso.setHasta(null);
            nuevas.add(permiso);
        }
        if (!nuevas.isEmpty()) {
            opcPerRepository.saveAllAndFlush(nuevas);
        }

        conservadas.addAll(nuevas);
        return construirDto(perfil, catalogo, conservadas);
    }

    private AccesosPerfilDto construirDto(Perfil perfil, List<Opcion> catalogo, List<OpcPer> vigentes) {
        Map<String, OpcPer> porOpcion = new LinkedHashMap<>();
        for (OpcPer permiso : vigentes) {
            porOpcion.putIfAbsent(permiso.getOpcion().getCodigoOpcion(), permiso);
        }
        List<OpcionAccesoDto> opciones = catalogo.stream()
                .map(opcion -> aDto(opcion, porOpcion.get(opcion.getCodigoOpcion())))
                .toList();
        return new AccesosPerfilDto(perfil.getCodigoPerfil(), perfil.getNombre(),
                Boolean.TRUE.equals(perfil.getActivo()), PerfilServicio.esProtegido(perfil.getCodigoPerfil()),
                opciones);
    }

    private OpcionAccesoDto aDto(Opcion opcion, OpcPer permiso) {
        return new OpcionAccesoDto(opcion.getCodigoOpcion(), opcion.getNombre(), opcion.getModulo(),
                opcion.getOperacion(), opcion.getDescripcion(),
                opcion.getSistema() == null ? null : opcion.getSistema().getCodigoSistema(),
                opcion.getSistema() == null ? null : opcion.getSistema().getNombre(),
                permiso != null,
                permiso == null ? null : permiso.getDesde(),
                permiso == null ? null : permiso.getAmbito());
    }

    private Usuario usuarioEnSesion(String codigoSesion) {
        if (codigoSesion == null || codigoSesion.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesion.");
        }
        return usuarioRepository.findById(codigoSesion).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesion."));
    }

    /** Maximo OPLnnn existente + 1 (1 si no hay ninguno). */
    private int siguienteNumeroPermiso() {
        int maximo = 0;
        for (String codigo : opcPerRepository.codigosCorrelativos()) {
            var coincidencia = CODIGO_CORRELATIVO.matcher(normalizar(codigo));
            if (coincidencia.matches()) {
                maximo = Math.max(maximo, Integer.parseInt(coincidencia.group(1)));
            }
        }
        return maximo + 1;
    }

    private static String normalizar(String codigo) {
        return codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
    }
}
