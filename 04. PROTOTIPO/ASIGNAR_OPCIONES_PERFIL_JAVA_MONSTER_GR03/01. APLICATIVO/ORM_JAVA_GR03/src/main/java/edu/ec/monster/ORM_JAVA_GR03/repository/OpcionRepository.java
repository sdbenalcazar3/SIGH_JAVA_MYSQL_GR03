package edu.ec.monster.ORM_JAVA_GR03.repository;

import edu.ec.monster.ORM_JAVA_GR03.modelo.Opcion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OpcionRepository extends JpaRepository<Opcion, String> {

    /** Catalogo asignable: SEOPC_ACTIVO = 1 y SEEST_CODIGO = 'A', ordenado por modulo, operacion y nombre. */
    @Query("""
            SELECT o FROM Opcion o
            JOIN FETCH o.sistema
            JOIN FETCH o.estado e
            WHERE o.activo = true AND e.codigoEstado = 'A'
            ORDER BY o.modulo ASC, o.operacion ASC, o.nombre ASC, o.codigoOpcion ASC
            """)
    List<Opcion> listarActivas();
}
