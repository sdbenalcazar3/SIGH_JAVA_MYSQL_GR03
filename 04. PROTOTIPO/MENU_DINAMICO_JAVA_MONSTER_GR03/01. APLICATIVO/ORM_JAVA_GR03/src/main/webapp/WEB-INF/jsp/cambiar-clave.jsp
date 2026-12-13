<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Cambiar Contraseña | SIGH GR03</title>
    <link rel="stylesheet" href="${ctx}/lib/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="${ctx}/lib/bootstrap-icons/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${ctx}/lib/sweetalert2/sweetalert2.min.css">
    <link rel="stylesheet" href="${ctx}/css/sigh.css">
</head>
<body data-ctx="<c:out value='${ctx}'/>">
<jsp:include page="/WEB-INF/jsp/fragments/menu-dinamico.jsp"/>

<main class="container contenido" id="moduloCambiarClave">
    <div class="d-flex flex-wrap justify-content-between align-items-end mb-4">
        <div>
            <div class="titulo-seccion mb-1">Seguridad &middot; Procesos &middot; Opción CCP</div>
            <h1 class="h3 mb-1" style="color: var(--navy)">Cambiar contraseña</h1>
            <p class="ayuda mb-0">
                Actualice la contraseña de su cuenta activa en <code>SEUSU_USUARI</code> (almacenada con hash SHA-256).
            </p>
        </div>
        <div class="mt-2">
            <a class="btn btn-light border btn-sm" href="${ctx}/inicio">
                <i class="bi bi-arrow-left mr-1"></i>Volver al inicio
            </a>
        </div>
    </div>

    <div class="row">
        <div class="col-lg-7 mb-4 mb-lg-0">
            <section class="panel">
                <div class="titulo-seccion mb-1">Credenciales de acceso</div>
                <h2 class="mb-3">Actualizar clave de sesión</h2>

                <form id="formCambiarClave" autocomplete="off" novalidate>
                    <div class="form-group">
                        <label class="small font-weight-bold" for="claveActual">
                            Contraseña actual <span class="text-danger">*</span>
                        </label>
                        <div class="input-group">
                            <div class="input-group-prepend">
                                <span class="input-group-text"><i class="bi bi-lock"></i></span>
                            </div>
                            <input type="password" class="form-control" id="claveActual"
                                   placeholder="Ingrese su contraseña actual" required autocomplete="current-password">
                            <div class="input-group-append">
                                <button class="btn btn-ver btn-toggle-clave" type="button"
                                        data-target="claveActual" title="Mostrar u ocultar contraseña">
                                    <i class="bi bi-eye"></i>
                                </button>
                            </div>
                        </div>
                    </div>

                    <div class="form-group">
                        <label class="small font-weight-bold" for="claveNueva">
                            Nueva contraseña <span class="text-danger">*</span>
                        </label>
                        <div class="input-group">
                            <div class="input-group-prepend">
                                <span class="input-group-text"><i class="bi bi-key"></i></span>
                            </div>
                            <input type="password" class="form-control" id="claveNueva"
                                   minlength="8" maxlength="64"
                                   placeholder="Entre 8 y 64 caracteres" required autocomplete="new-password">
                            <div class="input-group-append">
                                <button class="btn btn-ver btn-toggle-clave" type="button"
                                        data-target="claveNueva" title="Mostrar u ocultar contraseña">
                                    <i class="bi bi-eye"></i>
                                </button>
                            </div>
                        </div>
                    </div>

                    <div class="form-group">
                        <label class="small font-weight-bold" for="confirmacion">
                            Confirmar nueva contraseña <span class="text-danger">*</span>
                        </label>
                        <div class="input-group">
                            <div class="input-group-prepend">
                                <span class="input-group-text"><i class="bi bi-shield-check"></i></span>
                            </div>
                            <input type="password" class="form-control" id="confirmacion"
                                   minlength="8" maxlength="64"
                                   placeholder="Repita la nueva contraseña" required autocomplete="new-password">
                            <div class="input-group-append">
                                <button class="btn btn-ver btn-toggle-clave" type="button"
                                        data-target="confirmacion" title="Mostrar u ocultar contraseña">
                                    <i class="bi bi-eye"></i>
                                </button>
                            </div>
                        </div>
                    </div>

                    <div class="d-flex flex-wrap pt-2">
                        <button type="submit" class="btn btn-sigh mr-2 mb-2 px-4" id="btnGuardarClave">
                            <i class="bi bi-check2-circle mr-1"></i>Actualizar contraseña
                        </button>
                        <button type="button" class="btn btn-light border mb-2" id="btnLimpiarClave">
                            <i class="bi bi-eraser mr-1"></i>Limpiar
                        </button>
                    </div>
                </form>
            </section>
        </div>

        <div class="col-lg-5">
            <section class="panel">
                <h2>Cuenta en sesión</h2>
                <p class="ayuda">El cambio aplica únicamente al usuario autenticado.</p>
                <div class="dato"><span>Usuario</span><strong><c:out value="${usuario.usuario}"/></strong></div>
                <div class="dato"><span>Código</span><strong><c:out value="${usuario.codigoUsuario}"/></strong></div>
                <c:if test="${not empty persona}">
                    <div class="dato"><span>Titular</span><strong><c:out value="${persona.nombres} ${persona.apellidos}"/></strong></div>
                </c:if>
                <div class="dato border-bottom-0"><span>Opción</span><strong><span class="codigo">CCP</span></strong></div>
            </section>

            <section class="panel">
                <h2>Requisitos de la nueva clave</h2>
                <p class="ayuda mb-3">Validados tanto en la vista como en el servidor.</p>
                <ul class="clave-requisitos-lista">
                    <li id="reqLongitud"><i class="bi bi-circle mr-2"></i>Entre 8 y 64 caracteres de longitud.</li>
                    <li id="reqDistinta"><i class="bi bi-circle mr-2"></i>Debe ser distinta a la contraseña actual.</li>
                    <li id="reqCoincide"><i class="bi bi-circle mr-2"></i>La confirmación debe coincidir exactamente.</li>
                </ul>
            </section>
        </div>
    </div>
</main>

<script src="${ctx}/lib/sweetalert2/sweetalert2.all.min.js"></script>
<script src="${ctx}/js/menu-dinamico.js"></script>
<script>
(() => {
    "use strict";

    const ctx = document.body.dataset.ctx || "";
    const API = ctx + "/api/cuenta/cambiar-clave";

    const form = document.getElementById("formCambiarClave");
    const claveActual = document.getElementById("claveActual");
    const claveNueva = document.getElementById("claveNueva");
    const confirmacion = document.getElementById("confirmacion");
    const btnGuardar = document.getElementById("btnGuardarClave");
    const btnLimpiar = document.getElementById("btnLimpiarClave");

    const reqLongitud = document.getElementById("reqLongitud");
    const reqDistinta = document.getElementById("reqDistinta");
    const reqCoincide = document.getElementById("reqCoincide");

    function marcarRequisito(elemento, cumplido) {
        if (!elemento) {
            return;
        }
        elemento.classList.toggle("cumplido", cumplido);
        const icono = elemento.querySelector("i");
        if (icono) {
            icono.className = cumplido ? "bi bi-check-circle-fill mr-2" : "bi bi-circle mr-2";
        }
    }

    function actualizarRequisitos() {
        const actual = claveActual.value;
        const nueva = claveNueva.value;
        const conf = confirmacion.value;

        marcarRequisito(reqLongitud, nueva.length >= 8 && nueva.length <= 64);
        marcarRequisito(reqDistinta, nueva.length > 0 && actual.length > 0 && nueva !== actual);
        marcarRequisito(reqCoincide, nueva.length > 0 && nueva === conf);
    }

    document.querySelectorAll(".btn-toggle-clave").forEach(boton => {
        boton.addEventListener("click", () => {
            const input = document.getElementById(boton.dataset.target);
            if (!input) {
                return;
            }
            const oculto = input.type === "password";
            input.type = oculto ? "text" : "password";
            boton.innerHTML = oculto ? '<i class="bi bi-eye-slash"></i>' : '<i class="bi bi-eye"></i>';
        });
    });

    [claveActual, claveNueva, confirmacion].forEach(campo => {
        campo.addEventListener("input", actualizarRequisitos);
    });

    btnLimpiar.addEventListener("click", () => {
        form.reset();
        actualizarRequisitos();
        claveActual.focus();
    });

    async function leerMensaje(respuesta, defecto) {
        try {
            const datos = await respuesta.json();
            if (datos && typeof datos.mensaje === "string" && datos.mensaje.trim() !== "") {
                return datos.mensaje;
            }
            if (datos && typeof datos.detail === "string" && datos.detail.trim() !== "") {
                return datos.detail;
            }
            if (datos && datos.errores && typeof datos.errores === "object") {
                const primero = Object.values(datos.errores).find(v => typeof v === "string" && v.trim() !== "");
                if (primero) {
                    return primero;
                }
            }
        } catch (e) {
            // Sin cuerpo JSON
        }
        return defecto;
    }

    function mostrarAviso(icono, titulo, texto) {
        Swal.fire({
            icon: icono,
            titleText: titulo,
            text: texto,
            confirmButtonColor: "#127c78"
        });
    }

    form.addEventListener("submit", async evento => {
        evento.preventDefault();

        const actual = claveActual.value;
        const nueva = claveNueva.value;
        const conf = confirmacion.value;

        if (!actual.trim()) {
            mostrarAviso("warning", "Dato requerido", "Ingrese su contraseña actual.");
            claveActual.focus();
            return;
        }
        if (nueva.length < 8 || nueva.length > 64) {
            mostrarAviso("warning", "Contraseña no válida", "La nueva contraseña debe tener entre 8 y 64 caracteres.");
            claveNueva.focus();
            return;
        }
        if (nueva === actual) {
            mostrarAviso("warning", "Contraseña repetida", "La nueva contraseña debe ser distinta de la actual.");
            claveNueva.focus();
            return;
        }
        if (nueva !== conf) {
            mostrarAviso("warning", "Confirmación distinta", "La nueva contraseña y su confirmación no coinciden.");
            confirmacion.focus();
            return;
        }

        const htmlOriginal = btnGuardar.innerHTML;
        btnGuardar.disabled = true;
        btnGuardar.innerHTML = '<i class="bi bi-hourglass-split mr-1"></i>Guardando...';

        try {
            const respuesta = await fetch(API, {
                method: "POST",
                headers: {"Content-Type": "application/json", Accept: "application/json"},
                body: JSON.stringify({
                    claveActual: actual,
                    claveNueva: nueva,
                    confirmacion: conf
                })
            });

            if (respuesta.status === 401) {
                window.location.href = ctx + "/login?expirada";
                return;
            }
            if (respuesta.status === 403) {
                const msg403 = await leerMensaje(respuesta, "Su perfil no tiene asignada la opción CCP.");
                mostrarAviso("warning", "Acceso restringido", msg403);
                return;
            }
            if (!respuesta.ok) {
                const msgErr = await leerMensaje(respuesta, "No fue posible actualizar la contraseña.");
                mostrarAviso("warning", "No se actualizó la contraseña", msgErr);
                return;
            }

            const datos = await respuesta.json();
            const mensajeExito = (datos && datos.mensaje) || "Contraseña actualizada correctamente.";
            form.reset();
            actualizarRequisitos();

            Swal.fire({
                icon: "success",
                titleText: "Contraseña actualizada",
                text: mensajeExito,
                showCancelButton: true,
                confirmButtonText: "Ir al inicio",
                cancelButtonText: "Permanecer aquí",
                confirmButtonColor: "#127c78",
                cancelButtonColor: "#627d98"
            }).then(res => {
                if (res && res.isConfirmed) {
                    window.location.href = ctx + "/inicio";
                }
            });
        } catch (e) {
            mostrarAviso("error", "Error de conexión", "No fue posible comunicarse con el servidor para cambiar la contraseña.");
        } finally {
            btnGuardar.disabled = false;
            btnGuardar.innerHTML = htmlOriginal;
        }
    });

    actualizarRequisitos();
})();
</script>
</body>
</html>
