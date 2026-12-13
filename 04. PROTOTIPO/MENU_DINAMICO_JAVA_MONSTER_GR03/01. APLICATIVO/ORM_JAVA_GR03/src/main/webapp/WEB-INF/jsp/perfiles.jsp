<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activosIniciales" value="0"/>
<c:set var="asignacionesIniciales" value="0"/>
<c:forEach var="perfilItem" items="${listaPerfiles}">
    <c:if test="${perfilItem.activo()}">
        <c:set var="activosIniciales" value="${activosIniciales + 1}"/>
    </c:if>
    <c:set var="asignacionesIniciales" value="${asignacionesIniciales + perfilItem.usuariosAsignados()}"/>
</c:forEach>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gestión de Perfiles | SIGH GR03</title>
    <link rel="stylesheet" href="${ctx}/lib/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="${ctx}/lib/bootstrap-icons/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${ctx}/lib/sweetalert2/sweetalert2.min.css">
    <link rel="stylesheet" href="${ctx}/css/sigh.css">
</head>
<body data-ctx="<c:out value='${ctx}'/>"
      data-usuario-sesion="<c:out value='${usuario.codigoUsuario}'/>"
      data-tab-inicial="<c:out value='${tabInicial}'/>"
      data-puede-gestionar="<c:out value='${puedeGestionarPerfiles}'/>"
      data-puede-asignar="<c:out value='${puedeAsignarUsuarios}'/>"
      data-puede-accesos="<c:out value='${puedeAsignarOpciones}'/>">
<jsp:include page="/WEB-INF/jsp/fragments/menu-dinamico.jsp"/>

<main class="container contenido" id="moduloPerfiles">
    <div class="d-flex flex-wrap justify-content-between align-items-end mb-4">
        <div>
            <div class="titulo-seccion mb-1">Seguridad &middot; SEPER_PERFIL, SEUXP_USUPER &amp; SEOXP_OPCPER</div>
            <h1 class="h3 mb-1" style="color: var(--navy)">Gestión de perfiles, usuarios y accesos</h1>
            <p class="ayuda mb-0">
                Administración de perfiles en <code>SEPER_PERFIL</code> (código correlativo automático <code>P01</code>–<code>P99</code>),
                asignación de usuarios en <code>SEUXP_USUPER</code> y control de opciones en <code>SEOXP_OPCPER</code>.
            </p>
        </div>
        <c:if test="${puedeGestionarPerfiles}">
            <div class="mt-2">
                <button class="btn btn-sigh btn-sm" type="button" id="btnNuevoPerfil">
                    <i class="bi bi-plus-lg mr-1"></i>Nuevo perfil
                </button>
            </div>
        </c:if>
    </div>

    <div class="row mb-3">
        <div class="col-md-4 mb-2 mb-md-0">
            <div class="indicador">
                <span>Total de perfiles</span>
                <strong id="totalPerfiles"><c:out value="${listaPerfiles.size()}"/></strong>
            </div>
        </div>
        <div class="col-md-4 mb-2 mb-md-0">
            <div class="indicador">
                <span>Perfiles activos</span>
                <strong id="totalPerfilesActivos"><c:out value="${activosIniciales}"/></strong>
            </div>
        </div>
        <div class="col-md-4">
            <div class="indicador">
                <span>Asignaciones vigentes</span>
                <strong id="totalUsuariosAsignados"><c:out value="${asignacionesIniciales}"/></strong>
            </div>
        </div>
    </div>

    <section class="panel tabpage-sigh">
        <ul class="nav nav-tabs nav-tabs-sigh" id="tabPerfiles" role="tablist">
            <c:if test="${puedeGestionarPerfiles}">
                <li class="nav-item">
                    <a class="nav-link${tabInicial == '#paneGestion' ? ' active' : ''}" id="tab-gestion" data-toggle="tab" href="#paneGestion"
                       role="tab" aria-controls="paneGestion" aria-selected="${tabInicial == '#paneGestion' ? 'true' : 'false'}">
                        <i class="bi bi-shield-lock mr-1"></i>Gestión de Perfiles
                        <span class="badge badge-pill badge-tab ml-1" id="badgeTotalPerfiles"><c:out value="${listaPerfiles.size()}"/></span>
                    </a>
                </li>
            </c:if>
            <c:if test="${puedeAsignarUsuarios}">
                <li class="nav-item">
                    <a class="nav-link${tabInicial == '#paneAsignacion' ? ' active' : ''}" id="tab-asignacion" data-toggle="tab" href="#paneAsignacion"
                       role="tab" aria-controls="paneAsignacion" aria-selected="${tabInicial == '#paneAsignacion' ? 'true' : 'false'}">
                        <i class="bi bi-people mr-1"></i>Asignación de Usuarios
                        <span class="badge badge-pill badge-tab ml-1" id="badgeAsignadosTab">0</span>
                    </a>
                </li>
            </c:if>
            <c:if test="${puedeAsignarOpciones}">
                <li class="nav-item">
                    <a class="nav-link${tabInicial == '#paneAccesos' ? ' active' : ''}" id="tab-accesos" data-toggle="tab" href="#paneAccesos"
                       role="tab" aria-controls="paneAccesos" aria-selected="${tabInicial == '#paneAccesos' ? 'true' : 'false'}">
                        <i class="bi bi-key mr-1"></i>Accesos por Perfil
                        <span class="badge badge-pill badge-tab ml-1" id="badgeAccesosTab">0</span>
                    </a>
                </li>
            </c:if>
        </ul>

        <div class="tab-content tab-content-sigh" id="tabPerfilesContent">
            <!-- SUB-TAB 1: GESTIÓN DE PERFILES (PER) -->
            <c:if test="${puedeGestionarPerfiles}">
            <div class="tab-pane fade${tabInicial == '#paneGestion' ? ' show active' : ''}" id="paneGestion" role="tabpanel" aria-labelledby="tab-gestion">
                <div class="row">
                    <div class="col-lg-7 mb-4 mb-lg-0">
                        <div class="d-flex flex-wrap justify-content-between align-items-center mb-2">
                            <div>
                                <h2 class="mb-0">Perfiles registrados</h2>
                                <span id="contadorResultadosPerfiles" class="ayuda">
                                    Mostrando <c:out value="${listaPerfiles.size()}"/> de <c:out value="${listaPerfiles.size()}"/> perfiles
                                </span>
                            </div>
                            <button class="btn btn-light border btn-sm mt-2 mt-sm-0" type="button" id="btnLimpiarFiltrosPerfil">
                                <i class="bi bi-eraser mr-1"></i>Limpiar filtros
                            </button>
                        </div>

                        <div class="form-row align-items-end mb-3">
                            <div class="col-md-7 mb-2 mb-md-0">
                                <label class="small font-weight-bold" for="filtroTextoPerfil">Buscar por código o nombre</label>
                                <div class="input-group">
                                    <div class="input-group-prepend">
                                        <span class="input-group-text"><i class="bi bi-search"></i></span>
                                    </div>
                                    <input type="text" class="form-control" id="filtroTextoPerfil"
                                           placeholder="Ej. ADM, P01 o Auditoría" autocomplete="off">
                                </div>
                            </div>
                            <div class="col-md-5">
                                <label class="small font-weight-bold" for="filtroEstadoPerfil">Estado</label>
                                <select class="custom-select" id="filtroEstadoPerfil">
                                    <option value="">Todos los estados</option>
                                    <option value="true">Solo activos</option>
                                    <option value="false">Solo inactivos</option>
                                </select>
                            </div>
                        </div>

                        <div class="table-responsive">
                            <table class="table tabla-sigh tabla-perfiles mb-0">
                                <thead>
                                <tr>
                                    <th>Código</th>
                                    <th>Perfil</th>
                                    <th>Estado</th>
                                    <th>Usuarios</th>
                                    <th class="text-right">Acciones</th>
                                </tr>
                                </thead>
                                <tbody id="cuerpoTablaPerfiles">
                                <c:choose>
                                    <c:when test="${empty listaPerfiles}">
                                        <tr>
                                            <td colspan="5" class="text-center text-muted">No hay perfiles registrados.</td>
                                        </tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="perfil" items="${listaPerfiles}">
                                            <tr data-codigo="<c:out value='${perfil.codigo()}'/>">
                                                <td>
                                                    <span class="codigo"><c:out value="${perfil.codigo()}"/></span>
                                                    <c:if test="${perfil.protegido()}">
                                                        <span class="badge-protegido ml-1" title="Perfil protegido del sistema">
                                                            <i class="bi bi-lock-fill mr-1"></i>Protegido
                                                        </span>
                                                    </c:if>
                                                </td>
                                                <td>
                                                    <strong><c:out value="${perfil.nombre()}"/></strong>
                                                    <c:if test="${not empty perfil.descripcion()}">
                                                        <small class="d-block text-muted"><c:out value="${perfil.descripcion()}"/></small>
                                                    </c:if>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${perfil.activo()}">
                                                            <span class="estado-activo"><i class="bi bi-check-circle mr-1"></i>Activo</span>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="estado-inactivo"><i class="bi bi-x-circle mr-1"></i>Inactivo</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td>
                                                    <span class="badge-usuarios-perfil">
                                                        <c:out value="${perfil.usuariosAsignados()}"/>
                                                        <c:out value="${perfil.usuariosAsignados() == 1 ? ' usuario' : ' usuarios'}"/>
                                                    </span>
                                                </td>
                                                <td class="text-right text-nowrap">
                                                    <c:if test="${puedeAsignarOpciones}">
                                                        <button type="button" class="btn btn-icono btn-accesos mr-1 btn-accesos-perfil"
                                                                data-codigo="<c:out value='${perfil.codigo()}'/>"
                                                                title="Gestionar accesos del perfil">
                                                            <i class="bi bi-key"></i>
                                                        </button>
                                                    </c:if>
                                                    <c:if test="${puedeAsignarUsuarios}">
                                                        <button type="button" class="btn btn-icono btn-ver-personal mr-1 btn-asignar-perfil"
                                                                data-codigo="<c:out value='${perfil.codigo()}'/>"
                                                                title="Gestionar usuarios asignados">
                                                            <i class="bi bi-people"></i>
                                                        </button>
                                                    </c:if>
                                                    <button type="button" class="btn btn-icono btn-editar mr-1 btn-editar-perfil"
                                                            data-codigo="<c:out value='${perfil.codigo()}'/>"
                                                            title="${perfil.protegido() ? 'El perfil ADM está protegido y no se puede editar' : 'Editar perfil'}"
                                                            <c:if test="${perfil.protegido()}">disabled="disabled"</c:if>>
                                                        <i class="bi bi-pencil-square"></i>
                                                    </button>
                                                    <button type="button" class="btn btn-icono btn-eliminar btn-eliminar-perfil"
                                                            data-codigo="<c:out value='${perfil.codigo()}'/>"
                                                            title="${perfil.protegido() ? 'El perfil ADM está protegido y no se puede eliminar' : (!perfil.activo() ? 'El perfil ya se encuentra inactivo' : 'Eliminar perfil')}"
                                                            <c:if test="${perfil.protegido() || !perfil.activo()}">disabled="disabled"</c:if>>
                                                        <i class="bi bi-trash3"></i>
                                                    </button>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                                </tbody>
                            </table>
                        </div>
                    </div>

                    <div class="col-lg-5">
                        <div class="barra-subform p-3">
                            <div class="titulo-seccion mb-1">Formulario SEPER_PERFIL</div>
                            <h2 id="tituloFormPerfil" class="mb-3">Registrar perfil</h2>

                            <form id="formPerfil" autocomplete="off" novalidate>
                                <div class="form-group">
                                    <label class="small font-weight-bold" for="codigoPerfil">Código de perfil</label>
                                    <input type="text" class="form-control" id="codigoPerfil"
                                           placeholder="Autogenerado (P01–P99)" readonly>
                                    <small class="form-text text-muted" id="ayudaCodigoPerfil">
                                        El servidor genera automáticamente el código correlativo al registrar un nuevo perfil.
                                    </small>
                                </div>

                                <div class="form-group">
                                    <label class="small font-weight-bold" for="nombrePerfil">
                                        Nombre del perfil <span class="text-danger">*</span>
                                    </label>
                                    <input type="text" class="form-control" id="nombrePerfil" maxlength="100"
                                           placeholder="Ej. Auditoría Clínica" required>
                                    <small class="form-text text-muted">Obligatorio, único y de hasta 100 caracteres.</small>
                                </div>

                                <div class="form-group">
                                    <label class="small font-weight-bold" for="descripcionPerfil">Descripción</label>
                                    <textarea class="form-control" id="descripcionPerfil" rows="3" maxlength="500"
                                              placeholder="Alcance funcional y responsabilidades del perfil (opcional)"></textarea>
                                    <small class="form-text text-muted">Máximo 500 caracteres.</small>
                                </div>

                                <div class="form-group">
                                    <label class="small font-weight-bold" for="observacionesPerfil">Observaciones</label>
                                    <textarea class="form-control" id="observacionesPerfil" rows="3" maxlength="5000"
                                              placeholder="Notas administrativas o restricciones adicionales (opcional)"></textarea>
                                    <small class="form-text text-muted">Máximo 5000 caracteres.</small>
                                </div>

                                <div class="d-flex">
                                    <button class="btn btn-sigh flex-fill mr-2" type="submit" id="btnGuardarPerfil">
                                        <i class="bi bi-save mr-1"></i>Guardar
                                    </button>
                                    <button class="btn btn-light border" type="button" id="btnLimpiarFormPerfil"
                                            title="Limpiar formulario">
                                        <i class="bi bi-x-lg"></i>
                                    </button>
                                </div>
                            </form>
                        </div>
                    </div>
                </div>
            </div>
            </c:if>

            <!-- SUB-TAB 2: ASIGNACIÓN DE USUARIOS (AUP) -->
            <c:if test="${puedeAsignarUsuarios}">
            <div class="tab-pane fade${tabInicial == '#paneAsignacion' ? ' show active' : ''}" id="paneAsignacion" role="tabpanel" aria-labelledby="tab-asignacion">
                <div class="barra-perfil-activo mb-3">
                    <div class="form-row align-items-end">
                        <div class="col-md-5 form-group mb-2">
                            <label class="small font-weight-bold" for="selectorPerfilAsignacion">Perfil a gestionar</label>
                            <select class="custom-select" id="selectorPerfilAsignacion">
                                <option value="">-- Seleccione un perfil --</option>
                                <c:forEach var="perfilOpt" items="${listaPerfiles}">
                                    <option value="<c:out value='${perfilOpt.codigo()}'/>">
                                        <c:out value="${perfilOpt.codigo()} - ${perfilOpt.nombre()}${perfilOpt.protegido() ? ' [Protegido]' : ''}${!perfilOpt.activo() ? ' [Inactivo]' : ''}"/>
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="col-md-5 form-group mb-2">
                            <label class="small font-weight-bold" for="inputAmbitoAsignacion">Ámbito de asignación (SEUXP_AMBITO)</label>
                            <input type="text" class="form-control" id="inputAmbitoAsignacion" maxlength="255"
                                   placeholder="Opcional — por defecto: Asignacion desde modulo de perfiles" autocomplete="off">
                        </div>
                        <div class="col-md-2 form-group mb-2">
                            <button type="button" class="btn btn-light border btn-block" id="btnRecargarAsignacion"
                                    title="Recargar listas de usuarios">
                                <i class="bi bi-arrow-clockwise mr-1"></i>Actualizar
                            </button>
                        </div>
                    </div>
                    <div class="d-flex flex-wrap justify-content-between align-items-center mb-1">
                        <span id="infoPerfilSeleccionado" class="ayuda">
                            Seleccione un perfil para cargar sus usuarios disponibles y asignados.
                        </span>
                    </div>
                    <div id="alertaPerfilInactivo" class="alerta-perfil-inactivo d-none mt-2 mb-1">
                        <i class="bi bi-exclamation-triangle-fill mr-1"></i>
                        Este perfil se encuentra <strong>inactivo</strong>. No se pueden asignar nuevos usuarios hasta reactivarlo; solo se permite consultar o retirar asignaciones vigentes.
                    </div>
                </div>

                <div class="form-row align-items-end mb-3">
                    <div class="col-md-6">
                        <label class="small font-weight-bold" for="filtroBuscarUsuarios">Buscar usuarios en ambas listas</label>
                        <div class="input-group">
                            <div class="input-group-prepend">
                                <span class="input-group-text"><i class="bi bi-search"></i></span>
                            </div>
                            <input type="text" class="form-control" id="filtroBuscarUsuarios"
                                   placeholder="Filtrar por usuario, nombre o código..." autocomplete="off">
                            <div class="input-group-append">
                                <button class="btn btn-light border" type="button" id="btnLimpiarBusquedaUsuarios"
                                        title="Limpiar búsqueda">
                                    <i class="bi bi-x-lg"></i>
                                </button>
                            </div>
                        </div>
                    </div>
                    <div class="col-md-6 mt-2 mt-md-0 text-md-right">
                        <small class="text-muted">
                            Use <code>Ctrl</code> o <code>Shift</code> para seleccionar varios usuarios, o doble clic para mover uno.
                        </small>
                    </div>
                </div>

                <div class="row align-items-stretch">
                    <div class="col-md-5 mb-3 mb-md-0">
                        <div class="duallist-caja h-100 d-flex flex-column">
                            <div class="duallist-cabecera">
                                <h3><i class="bi bi-person-plus mr-1 text-info"></i>Usuarios disponibles</h3>
                                <span class="badge badge-pill badge-tab" id="contadorDisponibles">0</span>
                            </div>
                            <label class="sr-only" for="lstDisponibles">Usuarios disponibles para asignar</label>
                            <select id="lstDisponibles" multiple size="11" class="form-control listbox-sigh duallist-sigh flex-fill">
                                <option disabled>Seleccione un perfil para consultar usuarios disponibles.</option>
                            </select>
                            <small class="ayuda mt-2">
                                Usuarios activos (<code>SEEST_CODIGO = 'A'</code>) sin asignación vigente en este perfil.
                            </small>
                        </div>
                    </div>

                    <div class="col-md-2 mb-3 mb-md-0">
                        <div class="duallist-controles">
                            <button type="button" class="btn btn-duallist btn-duallist-asignar"
                                    id="btnAsignarSeleccionados" title="Asignar usuarios seleccionados" disabled>
                                &gt;
                            </button>
                            <button type="button" class="btn btn-duallist btn-duallist-asignar"
                                    id="btnAsignarTodos" title="Asignar todos los usuarios disponibles mostrados" disabled>
                                &gt;&gt;
                            </button>
                            <button type="button" class="btn btn-duallist btn-duallist-retirar"
                                    id="btnRetirarSeleccionados" title="Retirar usuarios seleccionados" disabled>
                                &lt;
                            </button>
                            <button type="button" class="btn btn-duallist btn-duallist-retirar"
                                    id="btnRetirarTodos" title="Retirar todos los usuarios asignados mostrados" disabled>
                                &lt;&lt;
                            </button>
                        </div>
                    </div>

                    <div class="col-md-5">
                        <div class="duallist-caja h-100 d-flex flex-column">
                            <div class="duallist-cabecera">
                                <h3><i class="bi bi-person-check mr-1 text-success"></i>Usuarios asignados</h3>
                                <span class="badge badge-pill badge-tab" id="contadorAsignados">0</span>
                            </div>
                            <label class="sr-only" for="lstAsignados">Usuarios asignados al perfil</label>
                            <select id="lstAsignados" multiple size="11" class="form-control listbox-sigh duallist-sigh flex-fill">
                                <option disabled>Seleccione un perfil para consultar usuarios asignados.</option>
                            </select>
                            <small class="ayuda mt-2">
                                El retiro actualiza <code>SEUXP_HASTA</code> y <code>SEUXP_VIGENT = 0</code> preservando el historial.
                            </small>
                        </div>
                    </div>
                </div>
            </div>
            </c:if>

            <!-- SUB-TAB 3: ACCESOS POR PERFIL (AOP) -->
            <c:if test="${puedeAsignarOpciones}">
            <div class="tab-pane fade${tabInicial == '#paneAccesos' ? ' show active' : ''}" id="paneAccesos" role="tabpanel" aria-labelledby="tab-accesos">
                <div class="row">
                    <!-- Sidebar izquierdo: perfiles buscables -->
                    <div class="col-lg-4 mb-4 mb-lg-0">
                        <div class="accesos-sidebar h-100 d-flex flex-column">
                            <div class="duallist-cabecera">
                                <h3><i class="bi bi-shield-check mr-1 text-info"></i>Perfiles</h3>
                                <span class="badge badge-pill badge-tab" id="contadorPerfilesAccesos">
                                    <c:out value="${listaPerfiles.size()}"/>
                                </span>
                            </div>

                            <div class="input-group input-group-sm mb-2">
                                <div class="input-group-prepend">
                                    <span class="input-group-text"><i class="bi bi-search"></i></span>
                                </div>
                                <input type="text" class="form-control" id="filtroPerfilesAccesos"
                                       placeholder="Buscar perfil..." autocomplete="off">
                                <div class="input-group-append">
                                    <button class="btn btn-light border" type="button" id="btnLimpiarFiltroPerfilesAccesos"
                                            title="Limpiar búsqueda de perfiles">
                                        <i class="bi bi-x-lg"></i>
                                    </button>
                                </div>
                            </div>

                            <div class="accesos-lista-perfiles flex-fill" id="listaPerfilesAccesos"
                                 role="listbox" aria-label="Listado de perfiles para asignar accesos">
                                <div class="text-center text-muted small py-4">Cargando perfiles...</div>
                            </div>

                            <small class="ayuda mt-2">
                                Seleccione un perfil para consultar o modificar sus opciones en <code>SEOXP_OPCPER</code>.
                            </small>
                        </div>
                    </div>

                    <!-- Panel derecho: cabecera, filtros y árbol colapsable -->
                    <div class="col-lg-8">
                        <div class="barra-perfil-activo accesos-cabecera mb-3">
                            <div class="d-flex flex-wrap justify-content-between align-items-start">
                                <div class="mb-2 mb-sm-0">
                                    <div class="d-flex flex-wrap align-items-center">
                                        <span class="codigo mr-2 d-none" id="codigoPerfilAccesos"></span>
                                        <h2 class="mb-0 mr-2" id="tituloPerfilAccesos">Seleccione un perfil</h2>
                                        <span class="badge-protegido mr-2 d-none" id="badgeProtegidoAccesos"
                                              title="Perfil protegido del sistema con acceso completo">
                                            <i class="bi bi-lock-fill mr-1"></i>Protegido
                                        </span>
                                        <span class="small font-weight-bold d-none" id="estadoPerfilAccesos"></span>
                                    </div>
                                    <div class="ayuda mt-1" id="resumenOpcionesAccesos">
                                        Elija un perfil en el panel izquierdo para cargar el catálogo de opciones activas.
                                    </div>
                                </div>
                                <div class="d-flex align-items-center">
                                    <span class="badge-cambios-pendientes mr-2 d-none" id="badgeCambiosAccesos">
                                        Cambios sin guardar
                                    </span>
                                    <button type="button" class="btn btn-light border btn-sm" id="btnRecargarAccesos"
                                            title="Recargar opciones del perfil" disabled>
                                        <i class="bi bi-arrow-clockwise mr-1"></i>Actualizar
                                    </button>
                                </div>
                            </div>

                            <div id="alertaPerfilProtegidoAccesos" class="alerta-perfil-protegido d-none mt-2 mb-1">
                                <i class="bi bi-lock-fill mr-1"></i>
                                El perfil <strong>ADM</strong> está protegido por el sistema: posee acceso completo a todas las opciones activas y se muestra en <strong>modo de solo lectura</strong>.
                            </div>

                            <div id="alertaPerfilInactivoAccesos" class="alerta-perfil-inactivo d-none mt-2 mb-1">
                                <i class="bi bi-exclamation-triangle-fill mr-1"></i>
                                Este perfil se encuentra <strong>inactivo</strong>. No se pueden modificar sus accesos hasta reactivarlo; las opciones se muestran en modo de solo lectura.
                            </div>
                        </div>

                        <div class="accesos-controles mb-3">
                            <div class="form-row align-items-end">
                                <div class="col-md-6 form-group mb-2">
                                    <label class="small font-weight-bold" for="inputAmbitoAccesos">
                                        Ámbito de asignación (<code>SEOXP_AMBITO</code>)
                                    </label>
                                    <input type="text" class="form-control form-control-sm" id="inputAmbitoAccesos"
                                           maxlength="255" autocomplete="off"
                                           placeholder="Opcional — por defecto: Asignacion de accesos desde modulo de perfiles" disabled>
                                </div>
                                <div class="col-md-6 form-group mb-2">
                                    <label class="small font-weight-bold" for="filtroOpcionesAccesos">Buscar opciones</label>
                                    <div class="input-group input-group-sm">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text"><i class="bi bi-search"></i></span>
                                        </div>
                                        <input type="text" class="form-control" id="filtroOpcionesAccesos"
                                               placeholder="Código, nombre, módulo u operación..." autocomplete="off">
                                        <div class="input-group-append">
                                            <button class="btn btn-light border" type="button" id="btnLimpiarFiltroOpciones"
                                                    title="Limpiar búsqueda de opciones">
                                                <i class="bi bi-x-lg"></i>
                                            </button>
                                        </div>
                                    </div>
                                </div>
                            </div>

                            <div class="d-flex flex-wrap justify-content-between align-items-center pt-1">
                                <div class="btn-group btn-group-sm mb-1 mb-sm-0" role="group" aria-label="Selección masiva">
                                    <button type="button" class="btn btn-light border" id="btnMarcarVisibles" disabled>
                                        <i class="bi bi-check2-square mr-1 text-info"></i>Marcar visibles
                                    </button>
                                    <button type="button" class="btn btn-light border" id="btnDesmarcarVisibles" disabled>
                                        <i class="bi bi-square mr-1 text-muted"></i>Desmarcar visibles
                                    </button>
                                </div>
                                <div class="btn-group btn-group-sm" role="group" aria-label="Control del árbol">
                                    <button type="button" class="btn btn-light border" id="btnExpandirArbol" disabled>
                                        <i class="bi bi-arrows-expand mr-1"></i>Expandir todo
                                    </button>
                                    <button type="button" class="btn btn-light border" id="btnColapsarArbol" disabled>
                                        <i class="bi bi-arrows-collapse mr-1"></i>Colapsar todo
                                    </button>
                                </div>
                            </div>
                        </div>

                        <div class="accesos-arbol" id="contenedorArbolAccesos">
                            <div class="text-center text-muted py-5">
                                <i class="bi bi-key d-block mb-2" style="font-size: 28px; color: var(--muted);"></i>
                                Seleccione un perfil para visualizar sus opciones disponibles.
                            </div>
                        </div>

                        <div class="accesos-pie mt-3" id="barraGuardarAccesos">
                            <span class="ayuda" id="estadoCambiosAccesos">
                                Los retiros conservan el historial en <code>SEOXP_OPCPER</code> (<code>SEOXP_VIGENT = 0</code>).
                            </span>
                            <div class="d-flex align-items-center mt-2 mt-sm-0">
                                <button type="button" class="btn btn-light border btn-sm mr-2" id="btnRestablecerAccesos" disabled>
                                    <i class="bi bi-arrow-counterclockwise mr-1"></i>Restablecer
                                </button>
                                <button type="button" class="btn btn-sigh btn-sm btn-guardar-accesos" id="btnGuardarAccesos" disabled>
                                    <i class="bi bi-save mr-1"></i>Guardar cambios
                                </button>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
            </c:if>
        </div>
    </section>
</main>

<script src="${ctx}/lib/sweetalert2/sweetalert2.all.min.js"></script>
<script src="${ctx}/js/menu-dinamico.js"></script>
<script src="${ctx}/js/perfiles.js"></script>
<c:if test="${puedeAsignarOpciones}">
    <script src="${ctx}/js/accesos-perfil.js"></script>
</c:if>
</body>
</html>
