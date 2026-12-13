<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${opcion.nombre}"/> | SIGH GR03</title>
    <link rel="stylesheet" href="${ctx}/lib/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="${ctx}/lib/bootstrap-icons/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${ctx}/lib/sweetalert2/sweetalert2.min.css">
    <link rel="stylesheet" href="${ctx}/css/sigh.css">
</head>
<body data-ctx="<c:out value='${ctx}'/>">
<jsp:include page="/WEB-INF/jsp/fragments/menu-dinamico.jsp"/>

<main class="container contenido" id="moduloInfo">
    <div class="d-flex flex-wrap justify-content-between align-items-end mb-4">
        <div>
            <div class="titulo-seccion mb-1">
                <c:out value="${opcion.modulo}"/> &middot; <c:out value="${opcion.operacion}"/>
            </div>
            <h1 class="h3 mb-1" style="color: var(--navy)">
                <span class="codigo mr-2"><c:out value="${opcion.codigoOpcion}"/></span>
                <c:out value="${opcion.nombre}"/>
            </h1>
            <c:if test="${not empty opcion.descripcion}">
                <p class="ayuda mb-0"><c:out value="${opcion.descripcion}"/></p>
            </c:if>
        </div>
        <div class="mt-2">
            <a class="btn btn-light border btn-sm" href="${ctx}/inicio">
                <i class="bi bi-arrow-left mr-1"></i>Volver al inicio
            </a>
        </div>
    </div>

    <section class="panel">
        <div class="titulo-seccion mb-2">Ficha de opción autorizada (SEOPC_OPCION)</div>
        <div class="modulo-meta-grid">
            <div class="modulo-meta-item">
                <span>Código</span>
                <strong><c:out value="${opcion.codigoOpcion}"/></strong>
            </div>
            <div class="modulo-meta-item">
                <span>Módulo</span>
                <strong><c:out value="${opcion.modulo}"/></strong>
            </div>
            <div class="modulo-meta-item">
                <span>Operación</span>
                <strong><c:out value="${opcion.operacion}"/></strong>
            </div>
            <div class="modulo-meta-item">
                <span>Sistema</span>
                <strong>
                    <c:choose>
                        <c:when test="${not empty opcion.sistema}">
                            <c:out value="${opcion.sistema.codigoSistema} · ${opcion.sistema.nombre}"/>
                        </c:when>
                        <c:otherwise>SG</c:otherwise>
                    </c:choose>
                </strong>
            </div>
            <div class="modulo-meta-item">
                <span>Modalidad</span>
                <strong>
                    <c:choose>
                        <c:when test="${not empty columnasCatalogo}">Consulta de solo lectura</c:when>
                        <c:otherwise>Vista informativa</c:otherwise>
                    </c:choose>
                </strong>
            </div>
        </div>
    </section>

    <c:choose>
        <c:when test="${not empty columnasCatalogo}">
            <section class="panel">
                <div class="d-flex flex-wrap justify-content-between align-items-center mb-3">
                    <div>
                        <h2 class="mb-0">Catálogo institucional (solo lectura)</h2>
                        <p class="ayuda mb-0" id="contadorCatalogo">
                            <c:out value="${registrosCatalogo.size()}"/> registro(s) cargado(s) desde <code>SIGH_GR3</code>.
                        </p>
                    </div>
                    <div class="input-group input-group-sm mt-2 mt-sm-0" style="max-width: 280px;">
                        <div class="input-group-prepend">
                            <span class="input-group-text"><i class="bi bi-search"></i></span>
                        </div>
                        <input type="text" class="form-control" id="filtroCatalogo"
                               placeholder="Filtrar registros..." autocomplete="off">
                    </div>
                </div>

                <c:if test="${opcion.codigoOpcion == 'USU'}">
                    <div class="nota mt-0 mb-3">
                        <i class="bi bi-shield-lock mr-1"></i>
                        Por seguridad, la consulta del catálogo de usuarios omite hashes de contraseña y credenciales sensibles.
                    </div>
                </c:if>

                <div class="table-responsive">
                    <table class="table table-hover tabla-sigh mb-0" id="tablaCatalogoModulo">
                        <thead>
                        <tr>
                            <c:forEach var="col" items="${columnasCatalogo}">
                                <th><c:out value="${col}"/></th>
                            </c:forEach>
                        </tr>
                        </thead>
                        <tbody id="cuerpoCatalogoModulo">
                        <c:choose>
                            <c:when test="${empty registrosCatalogo}">
                                <tr>
                                    <td colspan="${columnasCatalogo.size()}" class="text-center text-muted py-4">
                                        No existen registros disponibles en este catálogo.
                                    </td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="registro" items="${registrosCatalogo}">
                                    <tr class="fila-catalogo">
                                        <c:forEach var="col" items="${columnasCatalogo}" varStatus="estadoCol">
                                            <td>
                                                <c:choose>
                                                    <c:when test="${estadoCol.first}">
                                                        <span class="codigo"><c:out value="${registro[col]}"/></span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <c:out value="${registro[col]}"/>
                                                    </c:otherwise>
                                                </c:choose>
                                            </td>
                                        </c:forEach>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </section>
        </c:when>
        <c:otherwise>
            <section class="panel">
                <div class="modulo-info-vacio">
                    <i class="bi bi-info-circle"></i>
                    <div>
                        <h2 class="mb-2">Módulo habilitado en la arquitectura del menú dinámico</h2>
                        <p class="ayuda mb-2">
                            Su perfil vigente posee autorización activa en <code>SEOXP_OPCPER</code> para la opción
                            <strong><c:out value="${opcion.codigoOpcion} — ${opcion.nombre}"/></strong>, ubicada en
                            <strong><c:out value="${opcion.modulo} → ${opcion.operacion}"/></strong>.
                        </p>
                        <p class="ayuda mb-3">
                            Esta vista corresponde a un módulo informativo protegido del catálogo institucional SIGH GR03
                            sin mantenimiento CRUD independiente en este prototipo. El acceso es validado en servidor por
                            <code>SesionInterceptor</code> y <code>ModuloVistaControlador</code>.
                        </p>
                        <a class="btn btn-sigh btn-sm" style="height: auto; padding: 7px 14px;" href="${ctx}/inicio">
                            <i class="bi bi-house-door mr-1"></i>Regresar al panel principal
                        </a>
                    </div>
                </div>
            </section>
        </c:otherwise>
    </c:choose>
</main>

<script src="${ctx}/lib/sweetalert2/sweetalert2.all.min.js"></script>
<script src="${ctx}/js/menu-dinamico.js"></script>
<c:if test="${not empty columnasCatalogo}">
<script>
(() => {
    "use strict";

    const filtro = document.getElementById("filtroCatalogo");
    const cuerpo = document.getElementById("cuerpoCatalogoModulo");
    const contador = document.getElementById("contadorCatalogo");
    if (!filtro || !cuerpo) {
        return;
    }

    const filas = Array.from(cuerpo.querySelectorAll("tr.fila-catalogo"));
    const total = filas.length;

    filtro.addEventListener("input", () => {
        const termino = filtro.value.trim().toLowerCase();
        let visibles = 0;
        filas.forEach(fila => {
            const coincide = !termino || fila.textContent.toLowerCase().includes(termino);
            fila.classList.toggle("d-none", !coincide);
            if (coincide) {
                visibles++;
            }
        });
        if (contador) {
            contador.textContent = termino
                ? "Mostrando " + visibles + " de " + total + " registro(s)."
                : total + " registro(s) cargado(s) desde SIGH_GR3.";
        }
    });
})();
</script>
</c:if>
</body>
</html>
