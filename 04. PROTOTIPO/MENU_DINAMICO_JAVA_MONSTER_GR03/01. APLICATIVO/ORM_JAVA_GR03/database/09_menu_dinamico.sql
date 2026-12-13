-- =====================================================================
-- MENU_DINAMICO_JAVA_MONSTER_GR03 - Catalogo jerarquico y granular de opciones
-- Ejecutar despues de 01..08. Si se vuelve a ejecutar 01 o 06 hay que
-- ejecutar de nuevo este script (06 puede recrear REP como opcion activa).
-- No modifica el DDL de las tablas: inserta/actualiza SEOPC_OPCION y concede
-- en SEOXP_OPCPER. 100 % idempotente, MariaDB 10.4 (XAMPP) y MySQL 8.
-- SEOPC_MODULO = 1er nivel del menu; SEOPC_OPERAC = 2do nivel.
-- =====================================================================
USE SIGH_GR3;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 0. Catalogo oficial en una tabla temporal (vive solo en esta conexion).
-- ---------------------------------------------------------------------
DROP TEMPORARY TABLE IF EXISTS TMP_MENU_OPCION;

CREATE TEMPORARY TABLE TMP_MENU_OPCION (
    CODIGO  VARCHAR(3)   NOT NULL PRIMARY KEY,
    NOMBRE  VARCHAR(100) NOT NULL,
    MODULO  VARCHAR(255) NOT NULL,
    OPERAC  VARCHAR(255) NOT NULL,
    DESCRI  VARCHAR(255) NOT NULL
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

INSERT INTO TMP_MENU_OPCION (CODIGO, NOMBRE, MODULO, OPERAC, DESCRI) VALUES
('IMP', 'Importar Datos',            'Archivo',              'Procesos',           'Importacion de datos del SIGH'),
('EXP', 'Exportar Datos',            'Archivo',              'Procesos',           'Exportacion de datos del SIGH'),
('DEP', 'Departamentos',             'Personal',             'Adm. Tablas Básicas', 'Consulta, registro, edicion y eliminacion de departamentos'),
('CAR', 'Cargos',                    'Personal',             'Adm. Tablas Básicas', 'Consulta con ListBox, filtros y mantenimiento de cargos'),
('EMP', 'Personas',                  'Personal',             'Adm. Tablas Básicas', 'Mantenimiento de empleados con TabPage (datos generales, academicos y familiares)'),
('RDP', 'Reporte de Departamentos',  'Personal',             'Reportes',           'Reporte de departamentos en PDF y Excel'),
('RCA', 'Reporte de Cargos',         'Personal',             'Reportes',           'Reporte de cargos en PDF y Excel'),
('RPE', 'Reporte de Personal',       'Personal',             'Reportes',           'Reporte de personal en PDF y Excel'),
('BCO', 'Bancos',                    'Finanzas',             'Adm. Tablas Básicas', 'Catalogo de bancos'),
('PCU', 'Pago Cuentas',              'Finanzas',             'Adm. Tablas Básicas', 'Cuentas de pago'),
('PAC', 'Pacientes',                 'Finanzas',             'Adm. Tablas Básicas', 'Catalogo de pacientes'),
('RPA', 'Rol de Pago',               'Finanzas',             'Procesos',           'Generacion del rol de pago'),
('EFA', 'Emitir Factura',            'Finanzas',             'Procesos',           'Emision de facturas'),
('RFI', 'Reportes de Finanzas',      'Finanzas',             'Reportes',           'Reportes del area financiera'),
('SIS', 'Sistemas',                  'Seguridad',            'Adm. Tablas Básicas', 'Consulta de los sistemas registrados'),
('USU', 'Usuarios',                  'Seguridad',            'Adm. Tablas Básicas', 'Consulta de usuarios del sistema'),
('PER', 'Perfiles',                  'Seguridad',            'Adm. Tablas Básicas', 'Gestion de perfiles'),
('OPC', 'Opciones',                  'Seguridad',            'Adm. Tablas Básicas', 'Consulta del catalogo de opciones'),
('CCP', 'Cambiar Contraseña',        'Seguridad',            'Procesos',           'Cambio de la contraseña del usuario en sesion'),
('AUP', 'Asignar Usuario a Perfil',  'Seguridad',            'Procesos',           'Asignacion de usuarios a perfiles'),
('AOP', 'Asignar Opciones a Perfil', 'Seguridad',            'Procesos',           'Asignacion de opciones a perfiles'),
('RSE', 'Reportes de Seguridad',     'Seguridad',            'Reportes',           'Reportes del area de seguridad'),
('HOS', 'Hospital',                  'Gestión Hospitalaria', 'Adm. Tablas Básicas', 'Datos del hospital'),
('ESP', 'Especialidad',              'Gestión Hospitalaria', 'Adm. Tablas Básicas', 'Catalogo de especialidades'),
('AGE', 'Agenda de Turnos',          'Gestión Hospitalaria', 'Adm. Tablas Básicas', 'Agenda de turnos'),
('RGH', 'Reportes Hospitalarios',    'Gestión Hospitalaria', 'Reportes',           'Reportes de la gestion hospitalaria');

-- ---------------------------------------------------------------------
-- 1. Alinea las opciones que ya existen (nombre, jerarquia y estado).
-- ---------------------------------------------------------------------
UPDATE SEOPC_OPCION o
JOIN TMP_MENU_OPCION t ON t.CODIGO = o.SEOPC_CODIGO
SET o.SEOPC_NOMBRE = t.NOMBRE,
    o.SEOPC_MODULO = t.MODULO,
    o.SEOPC_OPERAC = t.OPERAC,
    o.SEOPC_DESCRI = t.DESCRI,
    o.SEOPC_ACTIVO = 1,
    o.SESIS_CODIGO = 'SG',
    o.SEEST_CODIGO = 'A';

-- ---------------------------------------------------------------------
-- 2. Inserta las que faltan. Si existe el trigger de 08, cada insercion
--    queda concedida a ADM en el acto.
-- ---------------------------------------------------------------------
INSERT INTO SEOPC_OPCION (
    SEOPC_CODIGO, SEOPC_NOMBRE, SEOPC_MODULO, SEOPC_OPERAC,
    SEOPC_DESCRI, SEOPC_ACTIVO, SESIS_CODIGO, SEEST_CODIGO
)
SELECT t.CODIGO, t.NOMBRE, t.MODULO, t.OPERAC, t.DESCRI, 1, 'SG', 'A'
FROM TMP_MENU_OPCION t
WHERE NOT EXISTS (SELECT 1 FROM SEOPC_OPCION o WHERE o.SEOPC_CODIGO = t.CODIGO)
ORDER BY t.CODIGO;

-- ---------------------------------------------------------------------
-- 3. REP (reportes monolitico) sale del TreeView. Los permisos vigentes que
--    ya la tengan se conservan: el backend los acepta como respaldo de
--    lectura de los tres reportes.
-- ---------------------------------------------------------------------
UPDATE SEOPC_OPCION
SET SEOPC_ACTIVO = 0,
    SEOPC_MODULO = 'Personal',
    SEOPC_OPERAC = 'Reportes'
WHERE SEOPC_CODIGO = 'REP';

-- ---------------------------------------------------------------------
-- 4. Concede a ADM toda opcion activa que no tenga vigente (cubre bases sin
--    el trigger de 08). Codigos OPLnnn a partir del maximo existente.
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
            AND (p.SEOXP_HASTA IS NULL OR p.SEOXP_HASTA > NOW())
      )
) f
CROSS JOIN (
    SELECT up.SEUSU_CODIGO
    FROM SEUXP_USUPER up
    WHERE up.SEPER_CODIGO = 'ADM'
      AND up.SEUXP_VIGENT = 1
      AND (up.SEUXP_HASTA IS NULL OR up.SEUXP_HASTA > NOW())
    ORDER BY up.SEUXP_CODIGO
    LIMIT 1
) c
WHERE f.base + f.fila <= 999;

DROP TEMPORARY TABLE IF EXISTS TMP_MENU_OPCION;
