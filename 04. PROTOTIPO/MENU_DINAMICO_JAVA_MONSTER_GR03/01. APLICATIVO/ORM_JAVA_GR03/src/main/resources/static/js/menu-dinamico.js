(() => {
    "use strict";

    const barra = document.getElementById("barraMenuDinamico");
    if (!barra) {
        return;
    }

    const nav = document.getElementById("navMenuDinamico");
    const btnToggle = document.getElementById("btnToggleMenuDinamico");
    const itemsRaiz = Array.from(barra.querySelectorAll(".menu-raiz-item"));

    function escaparHtml(valor) {
        return String(valor == null ? "" : valor)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function cerrarTodosLosMenus(devolverFoco) {
        let botonActivo = null;
        itemsRaiz.forEach(item => {
            if (item.classList.contains("abierto")) {
                const btn = item.querySelector(".menu-raiz-btn");
                if (btn) {
                    botonActivo = btn;
                    btn.setAttribute("aria-expanded", "false");
                }
                item.classList.remove("abierto");
            }
        });
        if (devolverFoco && botonActivo) {
            botonActivo.focus();
        }
    }

    function cerrarMenuMovil() {
        if (!nav || !btnToggle) {
            return;
        }
        nav.classList.remove("menu-movil-abierto");
        btnToggle.setAttribute("aria-expanded", "false");
    }

    function abrirMenu(itemObjetivo) {
        itemsRaiz.forEach(item => {
            const abierto = item === itemObjetivo;
            item.classList.toggle("abierto", abierto);
            const btn = item.querySelector(".menu-raiz-btn");
            if (btn) {
                btn.setAttribute("aria-expanded", abierto ? "true" : "false");
            }
        });
    }

    function marcarModuloActivo() {
        const hashActual = window.location.hash || "";
        const enlaceDep = barra.querySelector('.menu-item-link[data-codigo-opcion="DEP"]');
        if (enlaceDep && hashActual === "#seccionDepartamentos") {
            enlaceDep.classList.add("active");
        }

        itemsRaiz.forEach(item => {
            const tieneActivo = Boolean(item.querySelector(".menu-item-link.active"));
            item.classList.toggle("tiene-activo", tieneActivo);
        });
    }

    function mostrarEstadoSesion() {
        const ctx = barra.dataset.ctx || "";
        const usuario = barra.dataset.usuario || "—";
        const codigoUsuario = barra.dataset.codigoUsuario || "—";
        const nombreCompleto = barra.dataset.nombreCompleto || usuario;
        const tieneOpciones = barra.dataset.tieneOpciones === "true";
        const totalOpciones = barra.dataset.totalOpciones || "0";

        const estadoOpcionesHtml = tieneOpciones
            ? '<span class="estado-activo"><i class="bi bi-check-circle mr-1"></i>' + escaparHtml(totalOpciones) + ' opción(es) vigente(s)</span>'
            : '<span class="estado-inactivo"><i class="bi bi-exclamation-circle mr-1"></i>Acceso base (sin opciones)</span>';

        const html =
            '<div class="text-left small">' +
            '  <div class="dato"><span>Estado</span><strong class="estado-activo"><i class="bi bi-circle-fill mr-1" style="font-size:9px"></i>Conectado</strong></div>' +
            '  <div class="dato"><span>Usuario</span><strong>' + escaparHtml(usuario) + '</strong></div>' +
            '  <div class="dato"><span>Código</span><strong>' + escaparHtml(codigoUsuario) + '</strong></div>' +
            '  <div class="dato"><span>Titular</span><strong>' + escaparHtml(nombreCompleto) + '</strong></div>' +
            '  <div class="dato"><span>Permisos</span><strong>' + estadoOpcionesHtml + '</strong></div>' +
            '  <div class="dato border-bottom-0"><span>Base de datos</span><strong>SIGH_GR3</strong></div>' +
            '</div>';

        if (typeof Swal === "undefined") {
            return;
        }
        Swal.fire({
            icon: "info",
            titleText: "Estado de conexión",
            html: html,
            showCancelButton: true,
            confirmButtonText: "Ir al inicio",
            cancelButtonText: "Cerrar",
            confirmButtonColor: "#127c78",
            cancelButtonColor: "#627d98"
        }).then(resultado => {
            if (resultado && resultado.isConfirmed) {
                window.location.href = ctx + "/inicio";
            }
        });
    }

    function mostrarAcercaDe() {
        const html =
            '<div class="text-left small">' +
            '  <p class="mb-2"><strong>Sistema Integrado de Gestión Hospitalaria (SIGH GR03)</strong></p>' +
            '  <p class="text-muted mb-3">Prototipo web MVC con menú dinámico por perfil y doble validación de seguridad en servidor y vista.</p>' +
            '  <div class="dato"><span>Aplicación</span><strong>ORM_JAVA_GR03</strong></div>' +
            '  <div class="dato"><span>Plataforma</span><strong>Java 17 &middot; Spring Boot 4.0.6</strong></div>' +
            '  <div class="dato"><span>Interfaz</span><strong>JSP/JSTL &middot; Vanilla JS &middot; Bootstrap 4</strong></div>' +
            '  <div class="dato"><span>Reportes</span><strong>JasperReports 7.0.8 (PDF / XLSX)</strong></div>' +
            '  <div class="dato border-bottom-0"><span>Equipo</span><strong>ESPE &middot; Grupo 03</strong></div>' +
            '</div>';

        if (typeof Swal === "undefined") {
            return;
        }
        Swal.fire({
            icon: "info",
            titleText: "Acerca de SIGH GR03",
            html: html,
            confirmButtonText: "Aceptar",
            confirmButtonColor: "#127c78"
        });
    }

    // Toggle de cada menú raíz
    itemsRaiz.forEach(item => {
        const btn = item.querySelector(".menu-raiz-btn");
        if (!btn) {
            return;
        }
        btn.addEventListener("click", evento => {
            evento.stopPropagation();
            const yaAbierto = item.classList.contains("abierto");
            if (yaAbierto) {
                cerrarTodosLosMenus(false);
            } else {
                abrirMenu(item);
            }
        });
    });

    // Acciones internas del menú (Conectar / Acerca de)
    barra.querySelectorAll("[data-menu-accion]").forEach(boton => {
        boton.addEventListener("click", evento => {
            evento.preventDefault();
            const accion = boton.dataset.menuAccion;
            cerrarTodosLosMenus(false);
            cerrarMenuMovil();
            if (accion === "estado-sesion") {
                mostrarEstadoSesion();
            } else if (accion === "acerca-de") {
                mostrarAcercaDe();
            }
        });
    });

    // Cerrar menú al navegar a un ancla en la misma página (ej. /inicio#seccionDepartamentos)
    barra.querySelectorAll(".menu-item-link").forEach(enlace => {
        enlace.addEventListener("click", () => {
            cerrarTodosLosMenus(false);
            cerrarMenuMovil();
        });
    });

    // Botón hamburguesa en pantallas pequeñas
    if (btnToggle && nav) {
        btnToggle.addEventListener("click", evento => {
            evento.stopPropagation();
            const abierto = nav.classList.toggle("menu-movil-abierto");
            btnToggle.setAttribute("aria-expanded", abierto ? "true" : "false");
            if (!abierto) {
                cerrarTodosLosMenus(false);
            }
        });
    }

    // Cierre al hacer clic fuera de la barra
    document.addEventListener("click", evento => {
        if (!barra.contains(evento.target)) {
            cerrarTodosLosMenus(false);
            cerrarMenuMovil();
        }
    });

    // Cierre con tecla Escape
    document.addEventListener("keydown", evento => {
        if (evento.key === "Escape") {
            const habiaAbierto = itemsRaiz.some(item => item.classList.contains("abierto"));
            if (habiaAbierto) {
                cerrarTodosLosMenus(true);
            } else if (nav && nav.classList.contains("menu-movil-abierto")) {
                cerrarMenuMovil();
                if (btnToggle) {
                    btnToggle.focus();
                }
            }
        }
    });

    window.addEventListener("hashchange", marcarModuloActivo);
    marcarModuloActivo();
})();
