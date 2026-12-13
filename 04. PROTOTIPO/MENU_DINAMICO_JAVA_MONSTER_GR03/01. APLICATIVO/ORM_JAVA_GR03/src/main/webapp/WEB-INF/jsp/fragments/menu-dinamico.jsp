<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="menuCtx" value="${pageContext.request.contextPath}"/>
<c:set var="rutaActivaMenu" value="${rutaActual}"/>
<c:choose>
    <c:when test="${rutaActual == '/perfiles' && tabInicial == '#paneGestion'}">
        <c:set var="rutaActivaMenu" value="/perfiles?tab=gestion"/>
    </c:when>
    <c:when test="${rutaActual == '/perfiles' && tabInicial == '#paneAsignacion'}">
        <c:set var="rutaActivaMenu" value="/perfiles?tab=asignacion"/>
    </c:when>
    <c:when test="${rutaActual == '/perfiles' && tabInicial == '#paneAccesos'}">
        <c:set var="rutaActivaMenu" value="/perfiles?tab=accesos"/>
    </c:when>
    <c:when test="${rutaActual == '/reportes' && not empty tipoInicial}">
        <c:set var="rutaActivaMenu" value="/reportes?tipo=${tipoInicial}"/>
    </c:when>
</c:choose>
<c:choose>
    <c:when test="${not empty persona}">
        <c:set var="nombreCompletoMenu" value="${persona.nombres} ${persona.apellidos}"/>
    </c:when>
    <c:otherwise>
        <c:set var="nombreCompletoMenu" value="${usuario.usuario}"/>
    </c:otherwise>
</c:choose>
<header class="barra barra-menu-dinamico no-print"
        id="barraMenuDinamico"
        data-ctx="<c:out value='${menuCtx}'/>"
        data-usuario="<c:out value='${usuario.usuario}'/>"
        data-codigo-usuario="<c:out value='${usuario.codigoUsuario}'/>"
        data-nombre-completo="<c:out value='${nombreCompletoMenu}'/>"
        data-tiene-opciones="<c:out value='${not empty menuUsuario && menuUsuario.tieneOpciones}'/>"
        data-total-opciones="<c:out value='${not empty menuUsuario && not empty menuUsuario.codigosPermitidos ? menuUsuario.codigosPermitidos.size() : 0}'/>">
    <div class="container menu-dinamico-contenedor">
        <a class="marca marca-enlace" href="${menuCtx}/inicio" title="Ir al panel principal">
            <img src="${menuCtx}/img/monster-logo.png" alt="Monster">
            <div>
                <strong>SIGH</strong>
                <span>ORM_JAVA_GR03</span>
            </div>
        </a>

        <button type="button"
                class="menu-toggle-btn"
                id="btnToggleMenuDinamico"
                aria-controls="navMenuDinamico"
                aria-expanded="false"
                aria-label="Abrir o cerrar menú de navegación">
            <i class="bi bi-list"></i>
        </button>

        <nav class="menu-dinamico-nav" id="navMenuDinamico" aria-label="Menú principal del sistema">
            <ul class="menu-dinamico-lista" role="menubar">
                <!-- MENÚ FIJO: ARCHIVO -->
                <li class="menu-raiz-item" role="none">
                    <button type="button"
                            class="menu-raiz-btn"
                            role="menuitem"
                            aria-haspopup="true"
                            aria-expanded="false">
                        <i class="bi bi-folder2-open menu-raiz-icono"></i>
                        <span>Archivo</span>
                        <i class="bi bi-chevron-down menu-caret"></i>
                    </button>
                    <div class="menu-desplegable" role="menu" aria-label="Opciones de Archivo">
                        <div class="menu-subgrupo">
                            <div class="menu-subgrupo-titulo">Sesión</div>
                            <button type="button"
                                    class="menu-item-btn"
                                    role="menuitem"
                                    data-menu-accion="estado-sesion">
                                <i class="bi bi-plug menu-item-icono"></i>
                                <span>Conectar</span>
                                <span class="menu-badge-estado">Activa</span>
                            </button>
                        </div>

                        <c:if test="${not empty menuUsuario && not empty menuUsuario.opcionesArchivo}">
                            <div class="menu-separador" role="separator"></div>
                            <div class="menu-subgrupo">
                                <div class="menu-subgrupo-titulo">Procesos</div>
                                <c:forEach var="itemArchivo" items="${menuUsuario.opcionesArchivo}">
                                    <a class="menu-item-link${itemArchivo.ruta == rutaActivaMenu ? ' active' : ''}"
                                       role="menuitem"
                                       href="${menuCtx}${itemArchivo.ruta}"
                                       data-codigo-opcion="<c:out value='${itemArchivo.codigoOpcion}'/>"
                                       title="<c:out value='${empty itemArchivo.descripcion ? itemArchivo.nombre : itemArchivo.descripcion}'/>">
                                        <i class="bi <c:out value='${itemArchivo.icono}'/> menu-item-icono"></i>
                                        <span><c:out value="${itemArchivo.nombre}"/></span>
                                        <c:if test="${!itemArchivo.implementada}">
                                            <span class="menu-badge-info">Info</span>
                                        </c:if>
                                    </a>
                                </c:forEach>
                            </div>
                        </c:if>

                        <div class="menu-separador" role="separator"></div>
                        <div class="menu-subgrupo">
                            <a class="menu-item-link menu-item-peligro"
                               role="menuitem"
                               href="${menuCtx}/logout">
                                <i class="bi bi-box-arrow-right menu-item-icono"></i>
                                <span>Desconectar</span>
                            </a>
                        </div>
                    </div>
                </li>

                <!-- MENÚS DINÁMICOS POR PERFIL (solo módulos y subgrupos con opciones vigentes) -->
                <c:if test="${not empty menuUsuario && not empty menuUsuario.modulos}">
                    <c:forEach var="modulo" items="${menuUsuario.modulos}">
                        <c:if test="${not empty modulo.grupos}">
                            <li class="menu-raiz-item" role="none">
                                <button type="button"
                                        class="menu-raiz-btn"
                                        role="menuitem"
                                        aria-haspopup="true"
                                        aria-expanded="false">
                                    <i class="bi <c:out value='${modulo.icono}'/> menu-raiz-icono"></i>
                                    <span><c:out value="${modulo.nombreModulo}"/></span>
                                    <i class="bi bi-chevron-down menu-caret"></i>
                                </button>
                                <div class="menu-desplegable" role="menu" aria-label="Opciones de <c:out value='${modulo.nombreModulo}'/>">
                                    <c:forEach var="grupo" items="${modulo.grupos}" varStatus="estadoGrupo">
                                        <c:if test="${not empty grupo.items}">
                                            <c:if test="${!estadoGrupo.first}">
                                                <div class="menu-separador" role="separator"></div>
                                            </c:if>
                                            <div class="menu-subgrupo">
                                                <div class="menu-subgrupo-titulo"><c:out value="${grupo.nombreOperacion}"/></div>
                                                <c:forEach var="item" items="${grupo.items}">
                                                    <a class="menu-item-link${item.ruta == rutaActivaMenu ? ' active' : ''}"
                                                       role="menuitem"
                                                       href="${menuCtx}${item.ruta}"
                                                       data-codigo-opcion="<c:out value='${item.codigoOpcion}'/>"
                                                       title="<c:out value='${empty item.descripcion ? item.nombre : item.descripcion}'/>">
                                                        <i class="bi <c:out value='${item.icono}'/> menu-item-icono"></i>
                                                        <span><c:out value="${item.nombre}"/></span>
                                                        <c:if test="${!item.implementada}">
                                                            <span class="menu-badge-info">Info</span>
                                                        </c:if>
                                                    </a>
                                                </c:forEach>
                                            </div>
                                        </c:if>
                                    </c:forEach>
                                </div>
                            </li>
                        </c:if>
                    </c:forEach>
                </c:if>

                <!-- MENÚ FIJO: AYUDA -->
                <li class="menu-raiz-item" role="none">
                    <button type="button"
                            class="menu-raiz-btn"
                            role="menuitem"
                            aria-haspopup="true"
                            aria-expanded="false">
                        <i class="bi bi-question-circle menu-raiz-icono"></i>
                        <span>Ayuda</span>
                        <i class="bi bi-chevron-down menu-caret"></i>
                    </button>
                    <div class="menu-desplegable menu-desplegable-derecha" role="menu" aria-label="Opciones de Ayuda">
                        <div class="menu-subgrupo">
                            <div class="menu-subgrupo-titulo">Información</div>
                            <button type="button"
                                    class="menu-item-btn"
                                    role="menuitem"
                                    data-menu-accion="acerca-de">
                                <i class="bi bi-info-circle menu-item-icono"></i>
                                <span>Acerca de</span>
                            </button>
                        </div>
                    </div>
                </li>
            </ul>

            <div class="menu-usuario-zona">
                <a class="menu-home-btn${rutaActual == '/inicio' ? ' active' : ''}"
                   href="${menuCtx}/inicio"
                   title="Panel principal">
                    <i class="bi bi-house-door"></i>
                    <span class="d-lg-none ml-1">Inicio</span>
                </a>
                <span class="menu-usuario-pill" title="Usuario en sesión">
                    <i class="bi bi-person-circle mr-1"></i>
                    <span><c:out value="${usuario.usuario}"/></span>
                </span>
            </div>
        </nav>
    </div>
</header>
