-- =====================================================================
-- ASIGNAR_OPCIONES_PERFIL_JAVA_MONSTER_GR03 - Accesos completos para ADM
-- Ejecutar despues de 01..07 (volver a ejecutarlo si se reejecuta 01, que
-- elimina las tablas y con ellas el trigger).
-- No modifica el DDL de las tablas: solo concede en SEOXP_OPCPER y crea un trigger.
-- 100 % idempotente y compatible con MariaDB 10.4 (XAMPP) y MySQL 8.
-- En MySQL 8 con binlog activo, crear triggers requiere SUPER o
-- log_bin_trust_function_creators = 1.
-- =====================================================================
USE SIGH_GR3;

-- ---------------------------------------------------------------------
-- 1. Concede a ADM toda opcion activa que no tenga vigente.
--    Codigos OPLnnn consecutivos a partir del maximo existente; SEUSU_CODIGO
--    (quien concede) es el primer usuario vigente de ADM.
-- ---------------------------------------------------------------------
INSERT INTO SEOXP_OPCPER (
    SEOXP_CODIGO, SEOXP_AMBITO, SEOXP_VIGENT, SEOXP_DESDE, SEOXP_HASTA,
    SEPER_CODIGO, SEOPC_CODIGO, SEUSU_CODIGO
)
SELECT CONCAT('OPL', LPAD(f.base + f.fila, 3, '0')),
       'Acceso completo del perfil administrador',
       1, NOW(), NULL,
       'ADM', f.SEOPC_CODIGO, c.SEUSU_CODIGO
FROM (
    SELECT o.SEOPC_CODIGO,
           ROW_NUMBER() OVER (ORDER BY o.SEOPC_CODIGO) AS fila,
           (SELECT COALESCE(MAX(CAST(SUBSTRING(x.SEOXP_CODIGO, 4) AS UNSIGNED)), 0)
              FROM SEOXP_OPCPER x
             WHERE x.SEOXP_CODIGO REGEXP '^OPL[0-9]{3}$') AS base
    FROM SEOPC_OPCION o
    WHERE o.SEOPC_ACTIVO = 1
      AND o.SEEST_CODIGO = 'A'
      AND NOT EXISTS (
          SELECT 1 FROM SEOXP_OPCPER p
          WHERE p.SEPER_CODIGO = 'ADM'
            AND p.SEOPC_CODIGO = o.SEOPC_CODIGO
            AND p.SEOXP_VIGENT = 1
            AND p.SEOXP_HASTA IS NULL
      )
) f
CROSS JOIN (
    SELECT up.SEUSU_CODIGO
    FROM SEUXP_USUPER up
    WHERE up.SEPER_CODIGO = 'ADM'
      AND up.SEUXP_VIGENT = 1
      AND up.SEUXP_HASTA IS NULL
    ORDER BY up.SEUXP_CODIGO
    LIMIT 1
) c
WHERE f.base + f.fila <= 999;

-- ---------------------------------------------------------------------
-- 2. Toda opcion nueva se concede automaticamente a ADM (aunque nazca inactiva,
--    para que la tenga al activarse). Es una sola sentencia, sin DELIMITER.
--    Sin usuario vigente en ADM, o agotado OPL999, no concede nada.
-- ---------------------------------------------------------------------
DROP TRIGGER IF EXISTS trg_asignar_adm_nueva_opcion;

CREATE TRIGGER trg_asignar_adm_nueva_opcion
AFTER INSERT ON SEOPC_OPCION
FOR EACH ROW
INSERT INTO SEOXP_OPCPER (
    SEOXP_CODIGO, SEOXP_AMBITO, SEOXP_VIGENT, SEOXP_DESDE, SEOXP_HASTA,
    SEPER_CODIGO, SEOPC_CODIGO, SEUSU_CODIGO
)
SELECT CONCAT('OPL', LPAD(n.numero, 3, '0')),
       'Concesion automatica a ADM de una opcion nueva',
       1, NOW(), NULL,
       'ADM', NEW.SEOPC_CODIGO, c.SEUSU_CODIGO
FROM (
    SELECT COALESCE(MAX(CAST(SUBSTRING(x.SEOXP_CODIGO, 4) AS UNSIGNED)), 0) + 1 AS numero
    FROM SEOXP_OPCPER x
    WHERE x.SEOXP_CODIGO REGEXP '^OPL[0-9]{3}$'
) n
CROSS JOIN (
    SELECT up.SEUSU_CODIGO
    FROM SEUXP_USUPER up
    WHERE up.SEPER_CODIGO = 'ADM'
      AND up.SEUXP_VIGENT = 1
      AND up.SEUXP_HASTA IS NULL
    ORDER BY up.SEUXP_CODIGO
    LIMIT 1
) c
WHERE n.numero <= 999;
