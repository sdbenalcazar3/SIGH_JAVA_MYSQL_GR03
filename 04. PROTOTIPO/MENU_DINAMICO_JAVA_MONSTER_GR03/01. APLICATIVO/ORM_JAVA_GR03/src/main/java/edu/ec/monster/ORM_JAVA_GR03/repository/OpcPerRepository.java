package edu.ec.monster.ORM_JAVA_GR03.repository;

import edu.ec.monster.ORM_JAVA_GR03.modelo.OpcPer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Permiso vigente = SEOXP_VIGENT = 1 y SEOXP_HASTA nulo; el retiro es logico. */
public interface OpcPerRepository extends JpaRepository<OpcPer, String> {

    @Query("""
            SELECT o FROM OpcPer o
            WHERE o.perfil.codigoPerfil = :perfil AND o.vigente = true AND o.hasta IS NULL
            ORDER BY o.codigoPermiso ASC
            """)
    List<OpcPer> vigentesPorPerfil(@Param("perfil") String perfil);

    /** Opciones activas distintas con permiso vigente en el perfil. */
    @Query("""
            SELECT COUNT(DISTINCT o.opcion.codigoOpcion) FROM OpcPer o
            WHERE o.perfil.codigoPerfil = :perfil AND o.vigente = true AND o.hasta IS NULL
              AND o.opcion.activo = true AND o.opcion.estado.codigoEstado = 'A'
            """)
    long contarOpcionesVigentes(@Param("perfil") String perfil);

    /** Pares [codigoPerfil, total] con el mismo criterio de {@link #contarOpcionesVigentes}. */
    @Query("""
            SELECT o.perfil.codigoPerfil, COUNT(DISTINCT o.opcion.codigoOpcion) FROM OpcPer o
            WHERE o.vigente = true AND o.hasta IS NULL
              AND o.opcion.activo = true AND o.opcion.estado.codigoEstado = 'A'
            GROUP BY o.perfil.codigoPerfil
            """)
    List<Object[]> contarOpcionesVigentesPorPerfil();

    /** Codigos correlativos candidatos (OPL___); el servicio valida el patron exacto ^OPL\d{3}$. */
    @Query("SELECT o.codigoPermiso FROM OpcPer o WHERE o.codigoPermiso LIKE 'OPL___'")
    List<String> codigosCorrelativos();
}
