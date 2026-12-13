-- MySQL dump 10.13  Distrib 8.0.17, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: SIGH_GR3
-- ------------------------------------------------------
-- Server version	5.5.5-10.4.32-MariaDB

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `seopc_opcion`
--

DROP TABLE IF EXISTS `seopc_opcion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `seopc_opcion` (
  `SEOPC_CODIGO` varchar(3) NOT NULL,
  `SEOPC_NOMBRE` varchar(100) NOT NULL,
  `SEOPC_MODULO` varchar(255) NOT NULL,
  `SEOPC_OPERAC` varchar(255) NOT NULL,
  `SEOPC_DESCRI` text DEFAULT NULL,
  `SEOPC_ACTIVO` bit(1) NOT NULL,
  `SESIS_CODIGO` varchar(2) NOT NULL,
  `SEEST_CODIGO` varchar(1) NOT NULL,
  PRIMARY KEY (`SEOPC_CODIGO`),
  KEY `FK_SEOPC_SISTEMA` (`SESIS_CODIGO`),
  KEY `FK_SEOPC_ESTADO` (`SEEST_CODIGO`),
  CONSTRAINT `FK_SEOPC_ESTADO` FOREIGN KEY (`SEEST_CODIGO`) REFERENCES `seest_estado` (`SEEST_CODIGO`),
  CONSTRAINT `FK_SEOPC_SISTEMA` FOREIGN KEY (`SESIS_CODIGO`) REFERENCES `sesis_sistem` (`SESIS_CODIGO`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `seopc_opcion`
--

LOCK TABLES `seopc_opcion` WRITE;
/*!40000 ALTER TABLE `seopc_opcion` DISABLE KEYS */;
INSERT INTO `seopc_opcion` VALUES ('AGE','Agenda de turnos','Atencion','Consulta','Consulta de la agenda de turnos',0x01,'SG','A'),('CAR','Cargos','Personal','Mantenimiento','Consulta con ListBox, filtros y mantenimiento de cargos',0x01,'SG','A'),('DEP','Departamentos','Personal','Mantenimiento','Consulta, registro, edicion y eliminacion de departamentos',0x01,'SG','A'),('EMP','Empleados','Personal','Mantenimiento','Mantenimiento de empleados con TabPage (datos generales, academicos y familiares)',0x01,'SG','A'),('PER','Perfiles','Seguridad','Mantenimiento','Gestion de perfiles y asignacion de usuarios',0x01,'SG','A'),('REP','Reportes','Personal','Reportes','Generacion de reportes en PDF y Excel para departamentos, cargos y personal',0x01,'SG','A'),('USU','Usuarios','Seguridad','Consulta','Consulta de usuarios del sistema',0x01,'SG','A');
/*!40000 ALTER TABLE `seopc_opcion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `seoxp_opcper`
--

DROP TABLE IF EXISTS `seoxp_opcper`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `seoxp_opcper` (
  `SEOXP_CODIGO` varchar(6) NOT NULL,
  `SEOXP_AMBITO` varchar(255) NOT NULL,
  `SEOXP_VIGENT` bit(1) NOT NULL,
  `SEOXP_DESDE` datetime(6) NOT NULL,
  `SEOXP_HASTA` datetime(6) DEFAULT NULL,
  `SEPER_CODIGO` varchar(3) NOT NULL,
  `SEOPC_CODIGO` varchar(3) NOT NULL,
  `SEUSU_CODIGO` varchar(6) NOT NULL,
  PRIMARY KEY (`SEOXP_CODIGO`),
  KEY `FK_SEOXP_PERFIL` (`SEPER_CODIGO`),
  KEY `FK_SEOXP_OPCION` (`SEOPC_CODIGO`),
  KEY `FK_SEOXP_CONCEDE` (`SEUSU_CODIGO`),
  CONSTRAINT `FK_SEOXP_CONCEDE` FOREIGN KEY (`SEUSU_CODIGO`) REFERENCES `seusu_usuari` (`SEUSU_CODIGO`),
  CONSTRAINT `FK_SEOXP_OPCION` FOREIGN KEY (`SEOPC_CODIGO`) REFERENCES `seopc_opcion` (`SEOPC_CODIGO`),
  CONSTRAINT `FK_SEOXP_PERFIL` FOREIGN KEY (`SEPER_CODIGO`) REFERENCES `seper_perfil` (`SEPER_CODIGO`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `seoxp_opcper`
--

LOCK TABLES `seoxp_opcper` WRITE;
/*!40000 ALTER TABLE `seoxp_opcper` DISABLE KEYS */;
INSERT INTO `seoxp_opcper` VALUES ('OP0001','Consulta de usuarios',0x01,'2026-11-21 12:36:17.000000',NULL,'ADM','USU','U00001'),('OP0002','Consulta de agenda',0x01,'2026-11-21 12:36:17.000000',NULL,'ENF','AGE','U00001'),('OPL001','Mantenimiento de departamentos desde el login',0x01,'2026-11-21 12:36:17.000000',NULL,'ADM','DEP','U00001'),('OPL002','Mantenimiento de cargos con ListBox y filtros',0x01,'2026-11-22 12:36:17.000000',NULL,'ADM','CAR','U00001'),('OPL003','Mantenimiento de empleados con TabPage',0x01,'2026-11-22 15:37:12.846024',NULL,'ADM','EMP','U00001'),('OPL004','Reportes PDF y Excel',0x01,'2026-11-22 19:17:32.260368',NULL,'ADM','REP','U00001'),('OPL005','Gestion de perfiles y asignacion de usuarios',0x01,'2026-12-09 10:44:45.000000',NULL,'ADM','PER','U00001'),('OPL006','Acceso completo del perfil administrador',0x01,'2026-12-12 19:35:32.000000',NULL,'ADM','AGE','U00001'),('OPL007','Turno de enfermeria - acceso temporal a cargos',0x00,'2026-12-12 20:57:21.460259','2026-12-12 20:58:32.293825','ENF','CAR','U00001'),('OPL008','Turno de enfermeria - reasignacion de cargos',0x00,'2026-12-12 20:59:14.631124','2026-12-12 21:04:15.442369','ENF','CAR','U00001');
/*!40000 ALTER TABLE `seoxp_opcper` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-12 21:43:15
