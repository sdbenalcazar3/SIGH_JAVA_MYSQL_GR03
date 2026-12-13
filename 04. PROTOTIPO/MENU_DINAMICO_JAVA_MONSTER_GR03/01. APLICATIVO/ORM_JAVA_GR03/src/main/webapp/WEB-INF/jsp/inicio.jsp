<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="tieneOpciones" value="${tieneOpcionesMenu || (not empty menuUsuario && menuUsuario.tieneOpciones)}"/>
<c:set var="tieneOtrasOpciones" value="false"/>
<c:set var="tieneRealesOtras" value="false"/>
<c:set var="tieneInformativasOtras" value="false"/>
<c:if test="${not empty menuUsuario}">
    <c:forEach var="itemA" items="${menuUsuario.opcionesArchivo}">
        <c:if test="${itemA.codigoOpcion != 'DEP'}">
            <c:set var="tieneOtrasOpciones" value="true"/>
            <c:choose>
                <c:when test="${itemA.implementada}"><c:set var="tieneRealesOtras" value="true"/></c:when>
                <c:otherwise><c:set var="tieneInformativasOtras" value="true"/></c:otherwise>
            </c:choose>
        </c:if>
    </c:forEach>
    <c:forEach var="modA" items="${menuUsuario.modulos}">
        <c:forEach var="grpA" items="${modA.grupos}">
            <c:forEach var="itemM" items="${grpA.items}">
                <c:if test="${itemM.codigoOpcion != 'DEP'}">
                    <c:set var="tieneOtrasOpciones" value="true"/>
                    <c:choose>
                        <c:when test="${itemM.implementada}"><c:set var="tieneRealesOtras" value="true"/></c:when>
                        <c:otherwise><c:set var="tieneInformativasOtras" value="true"/></c:otherwise>
                    </c:choose>
                </c:if>
            </c:forEach>
        </c:forEach>
    </c:forEach>
</c:if>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Inicio | SIGH GR03</title>
    <link rel="stylesheet" href="${ctx}/lib/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="${ctx}/lib/bootstrap-icons/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${ctx}/lib/sweetalert2/sweetalert2.min.css">
    <link rel="stylesheet" href="${ctx}/css/sigh.css">
</head>
<body data-ctx="<c:out value='${ctx}'/>">
<jsp:include page="/WEB-INF/jsp/fragments/menu-dinamico.jsp"/>

<main class="container contenido">
    <div class="titulo-seccion mb-1">Panel principal</div>
    <h1 class="h3 mb-4" style="color: var(--navy)">Bienvenido, <c:out value="${persona.nombres}"/></h1>

    <div class="row">
        <div class="col-lg-4">
            <section class="panel">
                <div class="perfil-usuario mb-3">
                    <span class="avatar"><c:out value="${persona.nombres.substring(0,1)}${persona.apellidos.substring(0,1)}"/></span>
                    <div>
                        <h2 class="mb-0"><c:out value="${persona.nombres} ${persona.apellidos}"/></h2>
                        <span class="ayuda"><c:out value="${persona.funcion}"/></span>
                    </div>
                </div>
                <div class="dato"><span>Usuario</span><strong><c:out value="${usuario.usuario}"/></strong></div>
                <div class="dato"><span>Código</span><strong><c:out value="${usuario.codigoUsuario}"/></strong></div>
                <div class="dato"><span>Departamento</span><strong><c:out value="${persona.departamento.nombre}"/></strong></div>
                <div class="dato"><span>Cargo</span><strong><c:out value="${persona.cargo.nombre}"/></strong></div>
                <div class="dato"><span>Correo</span><strong><c:out value="${empty persona.correo ? 'Sin registro' : persona.correo}"/></strong></div>
            </section>

            <section class="panel">
                <h2>Perfiles vigentes</h2>
                <p class="ayuda">Asignados en SEUXP_USUPER.</p>
                <c:forEach var="perfil" items="${perfiles}">
                    <span class="etiqueta"><c:out value="${perfil.codigoPerfil} · ${perfil.nombre}"/></span>
                </c:forEach>
                <c:if test="${empty perfiles}">
                    <span class="ayuda">El usuario no tiene perfiles vigentes.</span>
                </c:if>
            </section>

            <section class="panel">
                <h2>Opciones habilitadas</h2>
                <p class="ayuda">Obtenidas de los permisos vigentes del perfil (<code>SEOXP_OPCPER</code>).</p>
                <c:choose>
                    <c:when test="${tieneOpciones && not empty menuUsuario}">
                        <div style="max-height: 390px; overflow-y: auto; padding-right: 2px;">
                            <c:forEach var="itemA" items="${menuUsuario.opcionesArchivo}">
                                <a class="opcion opcion-enlace" href="${ctx}${itemA.ruta}">
                                    <i class="bi <c:out value='${itemA.icono}'/>"></i>
                                    <div>
                                        <strong><c:out value="${itemA.nombre}"/></strong>
                                        <small>Archivo / Procesos</small>
                                    </div>
                                    <i class="bi bi-chevron-right ml-auto"></i>
                                </a>
                            </c:forEach>
                            <c:forEach var="modMenu" items="${menuUsuario.modulos}">
                                <c:forEach var="grpMenu" items="${modMenu.grupos}">
                                    <c:forEach var="itemMenu" items="${grpMenu.items}">
                                        <a class="opcion opcion-enlace" href="${ctx}${itemMenu.ruta}">
                                            <i class="bi <c:out value='${itemMenu.icono}'/>"></i>
                                            <div>
                                                <strong><c:out value="${itemMenu.nombre}"/></strong>
                                                <small><c:out value="${modMenu.nombreModulo} / ${grpMenu.nombreOperacion}"/></small>
                                            </div>
                                            <i class="bi bi-chevron-right ml-auto"></i>
                                        </a>
                                    </c:forEach>
                                </c:forEach>
                            </c:forEach>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <span class="ayuda">No tiene opciones vigentes asignadas a sus perfiles.</span>
                    </c:otherwise>
                </c:choose>
            </section>
        </div>

        <div class="col-lg-8">
            <c:choose>
                <c:when test="${!tieneOpciones}">
                    <section class="panel acceso-base-panel" id="estadoAccesoBase">
                        <div class="d-flex align-items-start" style="gap: 16px;">
                            <div class="acceso-base-icono">
                                <i class="bi bi-shield-exclamation"></i>
                            </div>
                            <div>
                                <div class="titulo-seccion mb-1">Sesión autenticada sin módulos asignados</div>
                                <h2 class="mb-2">Acceso base — No tiene opciones disponibles</h2>
                                <p class="ayuda mb-3">
                                    Su cuenta fue validada correctamente, pero sus perfiles vigentes no cuentan con
                                    opciones activas en <code>SEOXP_OPCPER</code>. En la barra superior dispone
                                    únicamente de <strong>Archivo</strong> (<em>Conectar / Desconectar</em>) y
                                    <strong>Ayuda</strong> (<em>Acerca de</em>).
                                </p>
                                <p class="ayuda mb-0">
                                    Comuníquese con el administrador del sistema para solicitar la asignación de opciones a su perfil.
                                </p>
                            </div>
                        </div>
                    </section>
                </c:when>
                <c:otherwise>
                    <c:if test="${tieneOtrasOpciones && not empty menuUsuario}">
                        <section class="panel" id="centroAccesosRapidos">
                            <div class="d-flex flex-wrap justify-content-between align-items-start mb-3">
                                <div>
                                    <div class="titulo-seccion mb-1">Navegación por perfil</div>
                                    <h2>Centro de accesos rápidos</h2>
                                    <p class="ayuda mb-0">
                                        Accesos directos a los módulos habilitados para su perfil vigente.
                                    </p>
                                </div>
                                <c:if test="${puedeGestionarDepartamentos}">
                                    <a class="btn btn-light border btn-sm mt-2 mt-sm-0" href="#seccionDepartamentos">
                                        <i class="bi bi-building mr-1"></i>Ir a Departamentos
                                    </a>
                                </c:if>
                            </div>

                            <c:if test="${tieneRealesOtras}">
                                <div class="accesos-rapidos-grid">
                                    <c:forEach var="itemA" items="${menuUsuario.opcionesArchivo}">
                                        <c:if test="${itemA.implementada && itemA.codigoOpcion != 'DEP'}">
                                            <a class="acceso-rapido-card" href="${ctx}${itemA.ruta}">
                                                <span class="acceso-rapido-icono"><i class="bi <c:out value='${itemA.icono}'/>"></i></span>
                                                <div class="acceso-rapido-cuerpo">
                                                    <strong><c:out value="${itemA.nombre}"/></strong>
                                                    <small>Archivo &middot; Procesos</small>
                                                </div>
                                            </a>
                                        </c:if>
                                    </c:forEach>
                                    <c:forEach var="modMenu" items="${menuUsuario.modulos}">
                                        <c:forEach var="grpMenu" items="${modMenu.grupos}">
                                            <c:forEach var="itemMenu" items="${grpMenu.items}">
                                                <c:if test="${itemMenu.implementada && itemMenu.codigoOpcion != 'DEP'}">
                                                    <a class="acceso-rapido-card" href="${ctx}${itemMenu.ruta}">
                                                        <span class="acceso-rapido-icono"><i class="bi <c:out value='${itemMenu.icono}'/>"></i></span>
                                                        <div class="acceso-rapido-cuerpo">
                                                            <strong><c:out value="${itemMenu.nombre}"/></strong>
                                                            <small><c:out value="${modMenu.nombreModulo} · ${grpMenu.nombreOperacion}"/></small>
                                                        </div>
                                                    </a>
                                                </c:if>
                                            </c:forEach>
                                        </c:forEach>
                                    </c:forEach>
                                </div>
                            </c:if>

                            <c:if test="${tieneInformativasOtras}">
                                <div class="${tieneRealesOtras ? 'mt-3 pt-3 border-top' : ''}">
                                    <c:if test="${tieneRealesOtras}">
                                        <div class="small font-weight-bold text-uppercase mb-2" style="color: var(--muted)">
                                            Otros módulos asignados
                                        </div>
                                    </c:if>
                                    <div class="${tieneRealesOtras ? 'accesos-rapidos-chips' : 'accesos-rapidos-grid'}">
                                        <c:forEach var="itemA" items="${menuUsuario.opcionesArchivo}">
                                            <c:if test="${!itemA.implementada && itemA.codigoOpcion != 'DEP'}">
                                                <c:choose>
                                                    <c:when test="${tieneRealesOtras}">
                                                        <a class="acceso-rapido-chip" href="${ctx}${itemA.ruta}" title="Archivo · Procesos">
                                                            <i class="bi <c:out value='${itemA.icono}'/>"></i>
                                                            <span><c:out value="${itemA.nombre}"/></span>
                                                        </a>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <a class="acceso-rapido-card" href="${ctx}${itemA.ruta}">
                                                            <span class="acceso-rapido-icono"><i class="bi <c:out value='${itemA.icono}'/>"></i></span>
                                                            <div class="acceso-rapido-cuerpo">
                                                                <strong><c:out value="${itemA.nombre}"/></strong>
                                                                <small>Archivo &middot; Procesos</small>
                                                            </div>
                                                        </a>
                                                    </c:otherwise>
                                                </c:choose>
                                            </c:if>
                                        </c:forEach>
                                        <c:forEach var="modMenu" items="${menuUsuario.modulos}">
                                            <c:forEach var="grpMenu" items="${modMenu.grupos}">
                                                <c:forEach var="itemMenu" items="${grpMenu.items}">
                                                    <c:if test="${!itemMenu.implementada && itemMenu.codigoOpcion != 'DEP'}">
                                                        <c:choose>
                                                            <c:when test="${tieneRealesOtras}">
                                                                <a class="acceso-rapido-chip" href="${ctx}${itemMenu.ruta}"
                                                                   title="<c:out value='${modMenu.nombreModulo} · ${grpMenu.nombreOperacion}'/>">
                                                                    <i class="bi <c:out value='${itemMenu.icono}'/>"></i>
                                                                    <span><c:out value="${itemMenu.nombre}"/></span>
                                                                </a>
                                                            </c:when>
                                                            <c:otherwise>
                                                                <a class="acceso-rapido-card" href="${ctx}${itemMenu.ruta}">
                                                                    <span class="acceso-rapido-icono"><i class="bi <c:out value='${itemMenu.icono}'/>"></i></span>
                                                                    <div class="acceso-rapido-cuerpo">
                                                                        <strong><c:out value="${itemMenu.nombre}"/></strong>
                                                                        <small><c:out value="${modMenu.nombreModulo} · ${grpMenu.nombreOperacion}"/></small>
                                                                    </div>
                                                                </a>
                                                            </c:otherwise>
                                                        </c:choose>
                                                    </c:if>
                                                </c:forEach>
                                            </c:forEach>
                                        </c:forEach>
                                    </div>
                                </div>
                            </c:if>
                        </section>
                    </c:if>

                    <c:if test="${puedeGestionarDepartamentos}">
                        <section class="panel" id="seccionDepartamentos">
                            <div class="d-flex flex-wrap justify-content-between align-items-start mb-3">
                                <div>
                                    <div class="titulo-seccion">Personal</div>
                                    <h2>Mantenimiento de departamentos</h2>
                                    <p class="ayuda mb-0">Tabla PEDEP_DEPART. Opción DEP habilitada para su perfil.</p>
                                </div>
                                <button class="btn btn-sigh btn-sm mt-2" type="button" id="btnNuevo">
                                    <i class="bi bi-plus-lg mr-1"></i>Nuevo departamento
                                </button>
                            </div>

                            <div class="row mb-3">
                                <div class="col-4"><div class="indicador"><span>Total</span><strong id="totalDep">0</strong></div></div>
                                <div class="col-4"><div class="indicador"><span>Activos</span><strong id="totalAct">0</strong></div></div>
                                <div class="col-4"><div class="indicador"><span>Personal asignado</span><strong id="totalPer">0</strong></div></div>
                            </div>

                            <form id="formDepartamento" class="form-row align-items-end mb-3 formulario-dep" autocomplete="off">
                                <div class="col-12 mb-2"><strong id="tituloForm" class="small text-uppercase" style="color: var(--teal-2)">Registrar departamento</strong></div>
                                <div class="col-md-2 mb-2">
                                    <label class="small font-weight-bold" for="codigo">Código</label>
                                    <input class="form-control" id="codigo" maxlength="3" placeholder="D04" required>
                                </div>
                                <div class="col-md-5 mb-2">
                                    <label class="small font-weight-bold" for="nombre">Nombre</label>
                                    <input class="form-control" id="nombre" maxlength="100" placeholder="Pediatría" required>
                                </div>
                                <div class="col-md-2 mb-2">
                                    <div class="custom-control custom-checkbox mb-2">
                                        <input type="checkbox" class="custom-control-input" id="activo" checked>
                                        <label class="custom-control-label small font-weight-bold" for="activo">Activo</label>
                                    </div>
                                </div>
                                <div class="col-md-3 mb-2 d-flex">
                                    <button class="btn btn-sigh flex-fill mr-2" type="submit" id="btnGuardar">
                                        <i class="bi bi-save mr-1"></i>Guardar
                                    </button>
                                    <button class="btn btn-light border" type="button" id="btnLimpiar" title="Limpiar">
                                        <i class="bi bi-x-lg"></i>
                                    </button>
                                </div>
                            </form>

                            <div class="d-flex flex-wrap mb-2">
                                <div class="input-group mr-2 mb-2" style="max-width: 260px">
                                    <div class="input-group-prepend"><span class="input-group-text"><i class="bi bi-search"></i></span></div>
                                    <input class="form-control" id="buscar" placeholder="Buscar por código o nombre">
                                </div>
                                <select class="custom-select mb-2" id="filtroEstado" style="max-width: 170px">
                                    <option value="">Todos los estados</option>
                                    <option value="true">Solo activos</option>
                                    <option value="false">Solo inactivos</option>
                                </select>
                            </div>

                            <div class="table-responsive">
                                <table class="table tabla-sigh mb-0">
                                    <thead>
                                    <tr>
                                        <th>Código</th>
                                        <th>Departamento</th>
                                        <th>Estado</th>
                                        <th>Personal</th>
                                        <th class="text-right">Acciones</th>
                                    </tr>
                                    </thead>
                                    <tbody id="cuerpoTabla">
                                    <tr><td colspan="5" class="text-center text-muted">Cargando departamentos...</td></tr>
                                    </tbody>
                                </table>
                            </div>
                        </section>
                    </c:if>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</main>

<script src="${ctx}/lib/sweetalert2/sweetalert2.all.min.js"></script>
<script src="${ctx}/js/menu-dinamico.js"></script>
<script>
    const paramsInicio = new URLSearchParams(window.location.search);
    if (paramsInicio.has("bienvenida")) {
        Swal.fire({toast: true, position: "top-end", icon: "success", title: "Inicio de sesión correcto",
            showConfirmButton: false, timer: 2200});
        history.replaceState(null, "", window.location.pathname);
    } else if (paramsInicio.has("sinPermiso")) {
        Swal.fire({
            icon: "warning",
            title: "Acceso restringido",
            text: "Su perfil no tiene asignada la opción requerida para acceder al módulo solicitado.",
            confirmButtonColor: "#127c78"
        });
        history.replaceState(null, "", window.location.pathname);
    }
</script>
<c:if test="${puedeGestionarDepartamentos}">
<script>
    const API = "${ctx}/api/departamentos";
    const form = document.getElementById("formDepartamento");
    const codigo = document.getElementById("codigo");
    const nombre = document.getElementById("nombre");
    const activo = document.getElementById("activo");
    const cuerpo = document.getElementById("cuerpoTabla");
    const buscar = document.getElementById("buscar");
    const filtroEstado = document.getElementById("filtroEstado");
    let departamentos = [];
    let editando = false;

    codigo.addEventListener("input", () => codigo.value = codigo.value.toUpperCase().replace(/[^A-Z0-9]/g, ""));
    nombre.addEventListener("input", () => nombre.value = nombre.value.replace(/[0-9]/g, ""));
    buscar.addEventListener("input", pintar);
    filtroEstado.addEventListener("change", pintar);
    document.getElementById("btnLimpiar").addEventListener("click", limpiar);
    document.getElementById("btnNuevo").addEventListener("click", () => { limpiar(); codigo.focus(); });

    form.addEventListener("submit", async (evento) => {
        evento.preventDefault();
        const departamento = {codigoDepartamento: codigo.value.trim(), nombre: nombre.value.trim(), activo: activo.checked};
        const error = validar(departamento);
        if (error) {
            return mostrarError(error);
        }
        const respuesta = await fetch(editando ? API + "/" + departamento.codigoDepartamento : API, {
            method: editando ? "PUT" : "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify(departamento)
        });
        if (!respuesta.ok) {
            return mostrarError(await leerMensaje(respuesta, "No se pudo guardar el departamento."));
        }
        const titulo = editando ? "Departamento actualizado" : "Departamento registrado";
        limpiar();
        await cargar();
        Swal.fire({icon: "success", title: titulo, confirmButtonColor: "#127c78"});
    });

    function validar(d) {
        if (!/^[A-Z0-9]{3}$/.test(d.codigoDepartamento)) return "El código debe tener 3 caracteres, por ejemplo D04.";
        if (d.nombre.length < 3) return "El nombre debe tener al menos 3 caracteres.";
        if (/[0-9]/.test(d.nombre)) return "El nombre no debe contener números.";
        if (!editando && departamentos.some(x => x.codigoDepartamento === d.codigoDepartamento))
            return "Ya existe un departamento con ese código.";
        if (departamentos.some(x => x.nombre.toLowerCase() === d.nombre.toLowerCase()
                && x.codigoDepartamento !== d.codigoDepartamento))
            return "Ya existe un departamento con ese nombre.";
        return null;
    }

    async function cargar() {
        const respuesta = await fetch(API + "/resumen");
        if (!respuesta.ok) {
            return mostrarError(await leerMensaje(respuesta, "No se pudo cargar la lista de departamentos."));
        }
        departamentos = await respuesta.json();
        document.getElementById("totalDep").textContent = departamentos.length;
        document.getElementById("totalAct").textContent = departamentos.filter(d => d.activo).length;
        document.getElementById("totalPer").textContent = departamentos.reduce((s, d) => s + d.personal, 0);
        pintar();
    }

    function pintar() {
        const texto = buscar.value.trim().toLowerCase();
        const estado = filtroEstado.value;
        const lista = departamentos
            .filter(d => !texto || d.codigoDepartamento.toLowerCase().includes(texto) || d.nombre.toLowerCase().includes(texto))
            .filter(d => estado === "" || String(d.activo) === estado);
        if (!lista.length) {
            cuerpo.innerHTML = '<tr><td colspan="5" class="text-center text-muted">No hay departamentos para mostrar.</td></tr>';
            return;
        }
        cuerpo.innerHTML = "";
        lista.forEach(d => {
            const fila = document.createElement("tr");
            fila.innerHTML =
                '<td><span class="codigo"></span></td><td class="nombre"></td>' +
                '<td>' + (d.activo ? '<span class="estado-activo"><i class="bi bi-check-circle mr-1"></i>Activo</span>'
                                   : '<span class="estado-inactivo"><i class="bi bi-x-circle mr-1"></i>Inactivo</span>') + '</td>' +
                '<td>' + d.personal + (d.personal === 1 ? ' persona' : ' personas') + '</td>' +
                '<td class="text-right">' +
                '<button class="btn btn-icono btn-ver-personal mr-1" title="Ver personal"><i class="bi bi-people"></i></button>' +
                '<button class="btn btn-icono btn-editar mr-1" title="Editar"><i class="bi bi-pencil-square"></i></button>' +
                '<button class="btn btn-icono btn-eliminar" title="Eliminar"><i class="bi bi-trash3"></i></button></td>';
            fila.querySelector(".codigo").textContent = d.codigoDepartamento;
            fila.querySelector(".nombre").textContent = d.nombre;
            fila.querySelector(".btn-ver-personal").addEventListener("click", () => verPersonal(d));
            fila.querySelector(".btn-editar").addEventListener("click", () => editar(d));
            fila.querySelector(".btn-eliminar").addEventListener("click", () => eliminar(d));
            cuerpo.appendChild(fila);
        });
    }

    async function verPersonal(d) {
        const respuesta = await fetch(API + "/" + encodeURIComponent(d.codigoDepartamento) + "/personal");
        if (!respuesta.ok) {
            return mostrarError(await leerMensaje(respuesta, "No se pudo consultar el personal."));
        }
        const personas = await respuesta.json();
        const tabla = document.createElement("table");
        tabla.className = "table table-sm tabla-sigh text-left mb-0";
        tabla.innerHTML = "<thead><tr><th>Código</th><th>Nombre</th><th>Cargo</th><th>Correo</th></tr></thead>";
        const tbody = document.createElement("tbody");
        personas.forEach(p => {
            const tr = document.createElement("tr");
            [p.codigoPersona, p.nombres + " " + p.apellidos, p.cargo || "-", p.correo || "Sin registro"].forEach(v => {
                const td = document.createElement("td"); td.textContent = v; tr.appendChild(td);
            });
            tbody.appendChild(tr);
        });
        if (!personas.length) {
            tbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">El departamento no tiene personal asignado.</td></tr>';
        }
        tabla.appendChild(tbody);
        Swal.fire({
            titleText: "Personal de " + d.nombre,
            html: tabla.outerHTML,
            width: 720,
            confirmButtonText: "Cerrar",
            confirmButtonColor: "#127c78"
        });
    }

    function editar(d) {
        editando = true;
        codigo.value = d.codigoDepartamento;
        codigo.readOnly = true;
        nombre.value = d.nombre;
        activo.checked = d.activo;
        document.getElementById("tituloForm").textContent = "Editar departamento " + d.codigoDepartamento;
        document.getElementById("btnGuardar").innerHTML = '<i class="bi bi-arrow-repeat mr-1"></i>Actualizar';
        nombre.focus();
    }

    function eliminar(d) {
        Swal.fire({
            icon: "warning", title: "Eliminar departamento",
            text: "Se eliminará " + d.codigoDepartamento + " - " + d.nombre + ".",
            showCancelButton: true, confirmButtonText: "Eliminar", cancelButtonText: "Cancelar",
            confirmButtonColor: "#b54747", cancelButtonColor: "#627d98"
        }).then(async (r) => {
            if (!r.isConfirmed) return;
            const respuesta = await fetch(API + "/" + encodeURIComponent(d.codigoDepartamento), {method: "DELETE"});
            if (!respuesta.ok) {
                return mostrarError(await leerMensaje(respuesta, "No se pudo eliminar el departamento."));
            }
            limpiar();
            await cargar();
            Swal.fire({icon: "success", title: "Departamento eliminado", confirmButtonColor: "#127c78"});
        });
    }

    function limpiar() {
        editando = false;
        form.reset();
        codigo.readOnly = false;
        activo.checked = true;
        document.getElementById("tituloForm").textContent = "Registrar departamento";
        document.getElementById("btnGuardar").innerHTML = '<i class="bi bi-save mr-1"></i>Guardar';
    }

    function mostrarError(texto) {
        Swal.fire({icon: "error", title: "Operación no completada", text: texto, confirmButtonColor: "#127c78"});
    }

    async function leerMensaje(respuesta, defecto) {
        if (respuesta.status === 401) {
            window.location.href = "${ctx}/login?expirada";
        }
        try {
            const datos = await respuesta.json();
            return datos.mensaje || defecto;
        } catch (e) {
            return defecto;
        }
    }

    cargar();
</script>
</c:if>
</body>
</html>
