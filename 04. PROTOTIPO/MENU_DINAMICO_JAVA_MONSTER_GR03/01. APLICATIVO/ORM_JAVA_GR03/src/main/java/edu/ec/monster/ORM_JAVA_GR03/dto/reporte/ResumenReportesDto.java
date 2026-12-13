package edu.ec.monster.ORM_JAVA_GR03.dto.reporte;

/**
 * Indicadores agregados (KPIs) expuestos por {@code GET /api/reportes/resumen}
 * para las tarjetas superiores de la vista de reportes. Un valor {@code null}
 * indica que el perfil no tiene permiso sobre ese reporte.
 */
public record ResumenReportesDto(
        Long totalDepartamentos,
        Long departamentosActivos,
        Long totalCargos,
        Long cargosActivos,
        Long totalPersonal,
        Long personalActivo) {}
