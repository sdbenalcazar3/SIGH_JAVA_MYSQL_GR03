package edu.ec.monster.ORM_JAVA_GR03.repository;

import edu.ec.monster.ORM_JAVA_GR03.modelo.Opcion;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, String> {

    Optional<Usuario> findByUsuarioIgnoreCase(String usuario);

    Optional<Usuario> findFirstByPersonaCorreoIgnoreCase(String correo);

    /** Usuarios en el estado indicado (SEEST_CODIGO), ordenados por nombre de usuario. */
    List<Usuario> findByEstadoCodigoEstadoOrderByUsuarioAsc(String codigoEstado);

    /**
     * Opciones efectivas: usuario activo -> asignacion vigente -> perfil activo -> permiso vigente ->
     * opcion activa. REP se admite inactiva (respaldo de lectura de los reportes).
     */
    @Query("""
            SELECT DISTINCT o FROM UsuPer a
            JOIN a.usuario u
            JOIN a.perfil p
            JOIN OpcPer x ON x.perfil = p
            JOIN x.opcion o
            WHERE u.codigoUsuario = :codigo
              AND u.estado.codigoEstado = 'A'
              AND a.vigente = true AND a.desde <= :ahora AND (a.hasta IS NULL OR a.hasta > :ahora)
              AND p.activo = true AND p.estado.codigoEstado = 'A'
              AND x.vigente = true AND x.desde <= :ahora AND (x.hasta IS NULL OR x.hasta > :ahora)
              AND o.estado.codigoEstado = 'A'
              AND (o.activo = true OR o.codigoOpcion = 'REP')
            """)
    List<Opcion> findOpcionesActivasPorUsuario(@Param("codigo") String codigo, @Param("ahora") LocalDateTime ahora);
}
