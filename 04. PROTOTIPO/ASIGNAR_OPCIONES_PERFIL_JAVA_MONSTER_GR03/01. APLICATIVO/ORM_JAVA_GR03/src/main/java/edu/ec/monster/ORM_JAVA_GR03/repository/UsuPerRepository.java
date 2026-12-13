package edu.ec.monster.ORM_JAVA_GR03.repository;

import edu.ec.monster.ORM_JAVA_GR03.modelo.UsuPer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Asignacion vigente = SEUXP_VIGENT = 1 y SEUXP_HASTA nulo; el retiro es logico. */
public interface UsuPerRepository extends JpaRepository<UsuPer, String> {

    @Query("""
            SELECT u FROM UsuPer u
            WHERE u.perfil.codigoPerfil = :perfil AND u.vigente = true AND u.hasta IS NULL
            ORDER BY u.codigoAsignacion ASC
            """)
    List<UsuPer> vigentesPorPerfil(@Param("perfil") String perfil);

    @Query("""
            SELECT u FROM UsuPer u
            WHERE u.usuario.codigoUsuario = :usuario AND u.vigente = true AND u.hasta IS NULL
            ORDER BY u.codigoAsignacion ASC
            """)
    List<UsuPer> vigentesPorUsuario(@Param("usuario") String usuario);

    @Query("""
            SELECT COUNT(u) > 0 FROM UsuPer u
            WHERE u.usuario.codigoUsuario = :usuario AND u.perfil.codigoPerfil = :perfil
              AND u.vigente = true AND u.hasta IS NULL
            """)
    boolean existeVigente(@Param("usuario") String usuario, @Param("perfil") String perfil);

    @Query("""
            SELECT u FROM UsuPer u
            WHERE u.usuario.codigoUsuario = :usuario AND u.perfil.codigoPerfil = :perfil
              AND u.vigente = true AND u.hasta IS NULL
            ORDER BY u.codigoAsignacion ASC
            """)
    List<UsuPer> buscarVigentes(@Param("usuario") String usuario, @Param("perfil") String perfil);

    @Query("""
            SELECT COUNT(u) FROM UsuPer u
            WHERE u.perfil.codigoPerfil = :perfil AND u.vigente = true AND u.hasta IS NULL
            """)
    long contarVigentes(@Param("perfil") String perfil);

    /** Pares [codigoPerfil, total] de asignaciones vigentes, para el resumen sin consultar perfil por perfil. */
    @Query("""
            SELECT u.perfil.codigoPerfil, COUNT(u) FROM UsuPer u
            WHERE u.vigente = true AND u.hasta IS NULL
            GROUP BY u.perfil.codigoPerfil
            """)
    List<Object[]> contarVigentesPorPerfil();

    /** Codigos correlativos candidatos (UP____); el servicio valida el patron exacto ^UP\d{4}$. */
    @Query("SELECT u.codigoAsignacion FROM UsuPer u WHERE u.codigoAsignacion LIKE 'UP____'")
    List<String> codigosCorrelativos();
}
