package edu.ec.monster.ORM_JAVA_GR03.servicio;

import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AsignacionPerfilDto;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.AsignarUsuariosRequest;
import edu.ec.monster.ORM_JAVA_GR03.dto.perfil.UsuarioAsignableDto;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Perfil;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Persona;
import edu.ec.monster.ORM_JAVA_GR03.modelo.UsuPer;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuPerRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Asignacion y retiro de usuarios a un perfil (SEUXP_USUPER). El retiro es logico: la fila conserva
 * SEUXP_HASTA y SEUXP_VIGENT = 0, y reasignar crea una fila nueva para preservar el historial.
 * Los errores de negocio son IllegalArgumentException (400); perfil inexistente 404.
 */
@Service
public class UsuarioPerfilServicio {

    public static final String AMBITO_POR_DEFECTO = "Asignacion desde modulo de perfiles";

    private static final Pattern CODIGO_CORRELATIVO = Pattern.compile("^UP(\\d{4})$");
    private static final int MAXIMO_CORRELATIVO = 9999;

    private final UsuPerRepository usuPerRepository;
    private final UsuarioRepository usuarioRepository;
    private final PerfilServicio perfilServicio;

    public UsuarioPerfilServicio(UsuPerRepository usuPerRepository, UsuarioRepository usuarioRepository,
            PerfilServicio perfilServicio) {
        this.usuPerRepository = usuPerRepository;
        this.usuarioRepository = usuarioRepository;
        this.perfilServicio = perfilServicio;
    }

    /** Asignados = vigentes del perfil; disponibles = usuarios activos sin asignacion vigente a ese perfil. */
    @Transactional(readOnly = true)
    public AsignacionPerfilDto listar(String codigoPerfil) {
        Perfil perfil = perfilServicio.buscar(codigoPerfil);
        return construirDto(perfil.getCodigoPerfil());
    }

    /**
     * Asigna varios usuarios en una sola transaccion. Todo se valida antes de insertar: si un usuario
     * no existe, esta inactivo o ya esta vigente en el perfil, no se crea ninguna fila (400).
     * @param codigoAsignador usuario en sesion; se guarda en SEUSU_CODIGO_ASIGNA
     */
    @Transactional
    public AsignacionPerfilDto asignar(String codigoPerfil, AsignarUsuariosRequest solicitud, String codigoAsignador) {
        Perfil perfil = perfilServicio.buscar(codigoPerfil);
        if (!Boolean.TRUE.equals(perfil.getActivo())) {
            throw new IllegalArgumentException("No se pueden asignar usuarios a un perfil inactivo.");
        }
        Usuario asignador = usuarioEnSesion(codigoAsignador);

        Set<String> codigos = new LinkedHashSet<>();
        if (solicitud != null && solicitud.codigosUsuario() != null) {
            for (String codigo : solicitud.codigosUsuario()) {
                if (codigo != null && !codigo.isBlank()) {
                    codigos.add(codigo.trim().toUpperCase(Locale.ROOT));
                }
            }
        }
        if (codigos.isEmpty()) {
            throw new IllegalArgumentException("Seleccione al menos un usuario.");
        }

        List<Usuario> usuarios = new ArrayList<>();
        for (String codigo : codigos) {
            Usuario usuario = usuarioRepository.findById(codigo).orElseThrow(() ->
                    new IllegalArgumentException("El usuario " + codigo + " no existe."));
            if (usuario.getEstado() == null
                    || !LoginServicio.ESTADO_ACTIVO.equalsIgnoreCase(usuario.getEstado().getCodigoEstado())) {
                throw new IllegalArgumentException("El usuario " + usuario.getUsuario()
                        + " esta inactivo y no puede recibir perfiles.");
            }
            if (usuPerRepository.existeVigente(codigo, perfil.getCodigoPerfil())) {
                throw new IllegalArgumentException("El usuario " + usuario.getUsuario()
                        + " ya tiene asignado el perfil " + perfil.getCodigoPerfil() + ".");
            }
            usuarios.add(usuario);
        }

        String ambito = solicitud.ambito() == null || solicitud.ambito().isBlank()
                ? AMBITO_POR_DEFECTO : solicitud.ambito().trim();
        LocalDateTime ahora = LocalDateTime.now();
        int siguiente = siguienteNumeroAsignacion();
        if (siguiente + usuarios.size() - 1 > MAXIMO_CORRELATIVO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No hay codigos de asignacion disponibles (UP0001..UP9999).");
        }
        List<UsuPer> nuevas = new ArrayList<>();
        for (Usuario usuario : usuarios) {
            UsuPer asignacion = new UsuPer();
            asignacion.setCodigoAsignacion(String.format("UP%04d", siguiente++));
            asignacion.setUsuario(usuario);
            asignacion.setPerfil(perfil);
            asignacion.setDesde(ahora);
            asignacion.setHasta(null);
            asignacion.setVigente(true);
            asignacion.setAmbito(ambito);
            asignacion.setAsignadoPor(asignador);
            nuevas.add(asignacion);
        }
        usuPerRepository.saveAllAndFlush(nuevas);
        return construirDto(perfil.getCodigoPerfil());
    }

    /**
     * Retiro logico: SEUXP_HASTA = ahora y SEUXP_VIGENT = 0. En el perfil ADM no se puede retirar el
     * ultimo usuario vigente ni retirarse a si mismo.
     */
    @Transactional
    public AsignacionPerfilDto retirar(String codigoPerfil, String codigoUsuario, String codigoSesion) {
        Perfil perfil = perfilServicio.buscar(codigoPerfil);
        String usuario = codigoUsuario == null ? "" : codigoUsuario.trim().toUpperCase(Locale.ROOT);
        List<UsuPer> vigentes = usuPerRepository.buscarVigentes(usuario, perfil.getCodigoPerfil());
        if (vigentes.isEmpty()) {
            throw new IllegalArgumentException("El usuario " + usuario + " no tiene asignado el perfil "
                    + perfil.getCodigoPerfil() + ".");
        }
        if (PerfilServicio.esProtegido(perfil.getCodigoPerfil())) {
            if (usuario.equalsIgnoreCase(codigoSesion == null ? "" : codigoSesion.trim())) {
                throw new IllegalArgumentException("No puede retirarse a si mismo del perfil "
                        + PerfilServicio.CODIGO_PERFIL_ADMIN + ".");
            }
            if (usuPerRepository.contarVigentes(perfil.getCodigoPerfil()) <= 1) {
                throw new IllegalArgumentException("No se puede retirar el ultimo usuario vigente del perfil "
                        + PerfilServicio.CODIGO_PERFIL_ADMIN + ".");
            }
        }
        LocalDateTime ahora = LocalDateTime.now();
        for (UsuPer asignacion : vigentes) {
            asignacion.setHasta(ahora);
            asignacion.setVigente(false);
        }
        usuPerRepository.saveAllAndFlush(vigentes);
        return construirDto(perfil.getCodigoPerfil());
    }

    private AsignacionPerfilDto construirDto(String codigoPerfil) {
        List<UsuPer> vigentes = usuPerRepository.vigentesPorPerfil(codigoPerfil);
        Set<String> asignadosCodigos = new HashSet<>();
        List<UsuarioAsignableDto> asignados = new ArrayList<>();
        for (UsuPer asignacion : vigentes) {
            Usuario usuario = asignacion.getUsuario();
            if (asignadosCodigos.add(usuario.getCodigoUsuario())) {
                asignados.add(aDto(usuario));
            }
        }
        asignados.sort(Comparator.comparing(UsuarioAsignableDto::usuario, String.CASE_INSENSITIVE_ORDER));

        List<UsuarioAsignableDto> disponibles = usuarioRepository
                .findByEstadoCodigoEstadoOrderByUsuarioAsc(LoginServicio.ESTADO_ACTIVO).stream()
                .filter(usuario -> !asignadosCodigos.contains(usuario.getCodigoUsuario()))
                .map(this::aDto)
                .toList();
        return new AsignacionPerfilDto(List.copyOf(asignados), disponibles);
    }

    private UsuarioAsignableDto aDto(Usuario usuario) {
        Persona persona = usuario.getPersona();
        String nombre = persona == null ? "" : ((persona.getNombres() == null ? "" : persona.getNombres()) + " "
                + (persona.getApellidos() == null ? "" : persona.getApellidos())).trim();
        return new UsuarioAsignableDto(usuario.getCodigoUsuario(), usuario.getUsuario(),
                nombre.isEmpty() ? usuario.getUsuario() : nombre);
    }

    private Usuario usuarioEnSesion(String codigoAsignador) {
        if (codigoAsignador == null || codigoAsignador.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesion.");
        }
        return usuarioRepository.findById(codigoAsignador).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesion."));
    }

    /** Maximo UPnnnn existente + 1 (1 si no hay ninguno). */
    private int siguienteNumeroAsignacion() {
        int maximo = 0;
        for (String codigo : usuPerRepository.codigosCorrelativos()) {
            var coincidencia = CODIGO_CORRELATIVO.matcher(codigo == null ? "" : codigo.toUpperCase(Locale.ROOT));
            if (coincidencia.matches()) {
                maximo = Math.max(maximo, Integer.parseInt(coincidencia.group(1)));
            }
        }
        return maximo + 1;
    }
}
