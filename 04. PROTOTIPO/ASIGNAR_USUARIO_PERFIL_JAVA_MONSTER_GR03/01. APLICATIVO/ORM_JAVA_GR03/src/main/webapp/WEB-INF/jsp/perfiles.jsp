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
<body data-ctx="<c:out value='${ctx}'/>" data-usuario-sesion="<c:out value='${usuario.codigoUsuario}'/>">
<header class="barra">
    <div class="container d-flex align-items-center justify-content-between">
        <div class="marca">
            <img src="${ctx}/img/monster-logo.png" alt="Monster">
            <div>
                <strong>SIGH</strong>
                <span>ORM_JAVA_GR03</span>
            </div>
        </div>
        <div class="d-flex align-items-center">
            <span class="mr-3 d-none d-md-inline"><i class="bi bi-person-circle mr-1"></i><c:out value="${usuario.usuario}"/></span>
            <a class="btn btn-salir btn-sm mr-2" href="${ctx}/inicio"><i class="bi bi-house-door mr-1"></i>Inicio</a>
            <a class="btn btn-salir btn-sm" href="${ctx}/logout"><i class="bi bi-box-arrow-right mr-1"></i>Salir</a>
        </div>
    </div>
</header>

<main class="container contenido" id="moduloPerfiles">
    <div class="d-flex flex-wrap justify-content-between align-items-end mb-4">
        <div>
            <div class="titulo-seccion mb-1">Seguridad &middot; SEPER_PERFIL &amp; SEUXP_USUPER</div>
            <h1 class="h3 mb-1" style="color: var(--navy)">Gestión de perfiles y asignación de usuarios</h1>
            <p class="ayuda mb-0">
                Administración de perfiles en <code>SEPER_PERFIL</code> (código correlativo automático <code>P01</code>–<code>P99</code>)
                y asignación vigente de usuarios en <code>SEUXP_USUPER</code> mediante dual-list.
            </p>
        </div>
        <div class="mt-2">
            <button class="btn btn-sigh btn-sm" type="button" id="btnNuevoPerfil">
                <i class="bi bi-plus-lg mr-1"></i>Nuevo perfil
            </button>
        </div>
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
            <li class="nav-item">
                <a class="nav-link active" id="tab-gestion" data-toggle="tab" href="#paneGestion"
                   role="tab" aria-controls="paneGestion" aria-selected="true">
                    <i class="bi bi-shield-lock mr-1"></i>Gestión de Perfiles
                    <span class="badge badge-pill badge-tab ml-1" id="badgeTotalPerfiles"><c:out value="${listaPerfiles.size()}"/></span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link" id="tab-asignacion" data-toggle="tab" href="#paneAsignacion"
                   role="tab" aria-controls="paneAsignacion" aria-selected="false">
                    <i class="bi bi-people mr-1"></i>Asignación de Usuarios
                    <span class="badge badge-pill badge-tab ml-1" id="badgeAsignadosTab">0</span>
                </a>
            </li>
        </ul>

        <div class="tab-content tab-content-sigh" id="tabPerfilesContent">
            <!-- SUB-TAB 1: GESTIÓN DE PERFILES -->
            <div class="tab-pane fade show active" id="paneGestion" role="tabpanel" aria-labelledby="tab-gestion">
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
                                                    <button type="button" class="btn btn-icono btn-ver-personal mr-1 btn-asignar-perfil"
                                                            data-codigo="<c:out value='${perfil.codigo()}'/>"
                                                            title="Gestionar usuarios asignados">
                                                        <i class="bi bi-people"></i>
                                                    </button>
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

            <!-- SUB-TAB 2: ASIGNACIÓN DE USUARIOS (DUAL-LIST) -->
            <div class="tab-pane fade" id="paneAsignacion" role="tabpanel" aria-labelledby="tab-asignacion">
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
        </div>
    </section>
</main>

<script src="${ctx}/lib/bootstrap/js/bootstrap.bundle.min.js"></script>
<script src="${ctx}/lib/sweetalert2/sweetalert2.all.min.js"></script>
<script src="${ctx}/js/perfiles.js"></script>
</body>
</html>
