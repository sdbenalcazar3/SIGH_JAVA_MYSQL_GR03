-- =====================================================================
-- ASIGNAR_USUARIO_PERFIL_JAVA_MONSTER_GR03 - Opcion PER y permiso para ADM
-- Ejecutar despues de 01_sigh_gr3.sql (y opcionalmente 02..06).
-- No modifica el DDL: solo registra la opcion PER (Perfiles) en SEOPC_OPCION
-- y la concede al perfil ADM en SEOXP_OPCPER.
-- 100 % idempotente y compatible con MariaDB 10.4 (XAMPP) y MySQL 8.
-- =====================================================================
USE SIGH_GR3;

-- ---------------------------------------------------------------------
-- 1. Registro de la opcion PER (Perfiles) en SEOPC_OPCION
-- ---------------------------------------------------------------------
INSERT INTO SEOPC_OPCION (
    SEOPC_CODIGO, SEOPC_NOMBRE, SEOPC_MODULO, SEOPC_OPERAC,
    SEOPC_DESCRI, SEOPC_ACTIVO, SESIS_CODIGO, SEEST_CODIGO
)
SELECT 'PER', 'Perfiles', 'Seguridad', 'Mantenimiento',
       'Gestion de perfiles y asignacion de usuarios', 1, 'SG', 'A'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM SEOPC_OPCION WHERE SEOPC_CODIGO = 'PER'
);

-- ---------------------------------------------------------------------
-- 2. Concesion de PER al perfil ADM en SEOXP_OPCPER.
--    El codigo es el siguiente OPLnnn libre (OPL005 tras los scripts 03..06);
--    SEUSU_CODIGO (quien concede) es el primer usuario vigente de ADM.
-- ---------------------------------------------------------------------
INSERT INTO SEOXP_OPCPER (
    SEOXP_CODIGO, SEOXP_AMBITO, SEOXP_VIGENT, SEOXP_DESDE, SEOXP_HASTA,
    SEPER_CODIGO, SEOPC_CODIGO, SEUSU_CODIGO
)
SELECT CONCAT('OPL', LPAD(
           (SELECT COALESCE(MAX(CAST(SUBSTRING(x.SEOXP_CODIGO, 4) AS UNSIGNED)), 0) + 1
              FROM SEOXP_OPCPER x
             WHERE x.SEOXP_CODIGO REGEXP '^OPL[0-9]+$'), 3, '0')),
       'Gestion de perfiles y asignacion de usuarios',
       1, NOW(), NULL,
       up.SEPER_CODIGO, 'PER', up.SEUSU_CODIGO
FROM SEUXP_USUPER up
WHERE up.SEPER_CODIGO = 'ADM'
  AND up.SEUXP_VIGENT = 1
  AND up.SEUXP_HASTA IS NULL
  AND EXISTS (SELECT 1 FROM SEOPC_OPCION WHERE SEOPC_CODIGO = 'PER')
  AND NOT EXISTS (
      SELECT 1 FROM SEOXP_OPCPER
      WHERE SEOPC_CODIGO = 'PER' AND SEPER_CODIGO = 'ADM'
  )
ORDER BY up.SEUXP_CODIGO
LIMIT 1;
