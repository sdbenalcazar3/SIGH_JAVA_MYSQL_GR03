package edu.ec.monster.ORM_JAVA_GR03.repository;

import edu.ec.monster.ORM_JAVA_GR03.modelo.Perfil;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PerfilRepository extends JpaRepository<Perfil, String> {

    List<Perfil> findAllByOrderByCodigoPerfilAsc();

    List<Perfil> findByActivoOrderByCodigoPerfilAsc(Boolean activo);

    /** Unicidad de nombre sin distinguir mayusculas, excluyendo el propio perfil en una edicion. */
    boolean existsByNombreIgnoreCaseAndCodigoPerfilNot(String nombre, String codigoPerfil);

    /** Codigos correlativos candidatos (P__); el servicio valida el patron exacto ^P\d{2}$. */
    @Query("SELECT p.codigoPerfil FROM Perfil p WHERE p.codigoPerfil LIKE 'P__'")
    List<String> codigosCorrelativos();
}
