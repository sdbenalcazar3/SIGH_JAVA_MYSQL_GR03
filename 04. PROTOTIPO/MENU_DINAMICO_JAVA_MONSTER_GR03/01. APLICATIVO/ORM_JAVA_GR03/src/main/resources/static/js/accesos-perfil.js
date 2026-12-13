(() => {
    "use strict";

    const paneAccesos = document.getElementById("paneAccesos");
    if (!paneAccesos) {
        return;
    }

    const ctx = document.body.dataset.ctx || "";
    const API_PERFILES = ctx + "/api/perfiles";

    // Sidebar de perfiles
    const badgeAccesosTab = document.getElementById("badgeAccesosTab");
    const contadorPerfilesAccesos = document.getElementById("contadorPerfilesAccesos");
    const filtroPerfilesAccesos = document.getElementById("filtroPerfilesAccesos");
    const btnLimpiarFiltroPerfilesAccesos = document.getElementById("btnLimpiarFiltroPerfilesAccesos");
    const listaPerfilesAccesos = document.getElementById("listaPerfilesAccesos");

    // Cabecera y alertas
    const codigoPerfilAccesos = document.getElementById("codigoPerfilAccesos");
    const tituloPerfilAccesos = document.getElementById("tituloPerfilAccesos");
    const badgeProtegidoAccesos = document.getElementById("badgeProtegidoAccesos");
    const estadoPerfilAccesos = document.getElementById("estadoPerfilAccesos");
    const resumenOpcionesAccesos = document.getElementById("resumenOpcionesAccesos");
    const badgeCambiosAccesos = document.getElementById("badgeCambiosAccesos");
    const btnRecargarAccesos = document.getElementById("btnRecargarAccesos");
    const alertaPerfilProtegidoAccesos = document.getElementById("alertaPerfilProtegidoAccesos");
    const alertaPerfilInactivoAccesos = document.getElementById("alertaPerfilInactivoAccesos");

    // Controles y árbol
    const inputAmbitoAccesos = document.getElementById("inputAmbitoAccesos");
    const filtroOpcionesAccesos = document.getElementById("filtroOpcionesAccesos");
    const btnLimpiarFiltroOpciones = document.getElementById("btnLimpiarFiltroOpciones");
    const btnMarcarVisibles = document.getElementById("btnMarcarVisibles");
    const btnDesmarcarVisibles = document.getElementById("btnDesmarcarVisibles");
    const btnExpandirArbol = document.getElementById("btnExpandirArbol");
    const btnColapsarArbol = document.getElementById("btnColapsarArbol");
    const contenedorArbolAccesos = document.getElementById("contenedorArbolAccesos");

    // Pie de guardado
    const estadoCambiosAccesos = document.getElementById("estadoCambiosAccesos");
    const btnRestablecerAccesos = document.getElementById("btnRestablecerAccesos");
    const btnGuardarAccesos = document.getElementById("btnGuardarAccesos");

    // Estado interno
    let perfiles = [];
    let codigoSeleccionado = "";
    let codigoCargado = "";
    let perfilActualDto = null;
    let opcionesActuales = [];
    let seleccionInicial = new Set();
    let seleccionActual = new Set();
    let modulosColapsados = new Set();
    let solicitudSeq = 0;
    let cargando = false;
    let guardando = false;
    let confirmandoDescarte = false;

    // ------------------------------------------------------------------
    // Utilidades HTTP y notificaciones
    // ------------------------------------------------------------------
    function redirigirLogin() {
        window.location.href = ctx + "/login?expirada";
    }

    function mostrarError(texto, titulo) {
        Swal.fire({
            icon: "error",
            titleText: titulo || "Operación no completada",
            text: texto,
            confirmButtonColor: "#127c78"
        });
    }

    function mostrarExitoToast(titulo) {
        Swal.fire({
            toast: true,
            position: "top-end",
            icon: "success",
            titleText: titulo,
            showConfirmButton: false,
            timer: 2200
        });
    }

    async function confirmarDescartarCambios(mensaje) {
        if (contarCambiosPendientes() === 0) {
            return true;
        }
        if (confirmandoDescarte) {
            return false;
        }
        confirmandoDescarte = true;
        try {
            const resultado = await Swal.fire({
                icon: "warning",
                titleText: "Cambios sin guardar",
                text: mensaje,
                showCancelButton: true,
                confirmButtonText: "Descartar cambios",
                cancelButtonText: "Seguir editando",
                confirmButtonColor: "#b54747",
                cancelButtonColor: "#627d98"
            });
            return Boolean(resultado && resultado.isConfirmed);
        } finally {
            confirmandoDescarte = false;
        }
    }

    async function leerMensaje(respuesta, defecto) {
        if (respuesta.status === 401) {
            redirigirLogin();
            return "Debe iniciar sesión.";
        }
        try {
            const datos = await respuesta.json();
            if (datos && typeof datos.mensaje === "string" && datos.mensaje.trim() !== "") {
                return datos.mensaje;
            }
            if (datos && typeof datos.detail === "string" && datos.detail.trim() !== "") {
                return datos.detail;
            }
            return defecto;
        } catch (e) {
            return defecto;
        }
    }

    function normalizarTexto(valor) {
        return (valor || "").trim().toLowerCase();
    }

    function formatearFecha(valor) {
        if (!valor) {
            return "";
        }
        if (typeof valor === "string") {
            const limpia = valor.replace("T", " ").slice(0, 16);
            return limpia;
        }
        if (Array.isArray(valor) && valor.length >= 3) {
            const pad = n => String(n).padStart(2, "0");
            const fecha = valor[0] + "-" + pad(valor[1]) + "-" + pad(valor[2]);
            if (valor.length >= 5) {
                return fecha + " " + pad(valor[3]) + ":" + pad(valor[4]);
            }
            return fecha;
        }
        return "";
    }

    function esEditable() {
        return Boolean(
            perfilActualDto &&
            codigoCargado &&
            codigoCargado === codigoSeleccionado &&
            perfilActualDto.activo &&
            !perfilActualDto.protegido
        );
    }

    function esProtegido() {
        return Boolean(
            perfilActualDto &&
            codigoCargado &&
            codigoCargado === codigoSeleccionado &&
            perfilActualDto.protegido
        );
    }

    function esInactivo() {
        return Boolean(
            perfilActualDto &&
            codigoCargado &&
            codigoCargado === codigoSeleccionado &&
            !perfilActualDto.activo &&
            !perfilActualDto.protegido
        );
    }

    function contarCambiosPendientes() {
        if (!esEditable()) {
            return 0;
        }
        let cambios = 0;
        opcionesActuales.forEach(op => {
            const tenia = seleccionInicial.has(op.codigoOpcion);
            const tiene = seleccionActual.has(op.codigoOpcion);
            if (tenia !== tiene) {
                cambios++;
            }
        });
        return cambios;
    }

    // ------------------------------------------------------------------
    // Sidebar de perfiles
    // ------------------------------------------------------------------
    function filtrarPerfilesSidebar() {
        const termino = normalizarTexto(filtroPerfilesAccesos.value);
        if (!termino) {
            return perfiles;
        }
        return perfiles.filter(p => {
            return normalizarTexto(p.codigo).includes(termino)
                || normalizarTexto(p.nombre).includes(termino)
                || normalizarTexto(p.descripcion).includes(termino);
        });
    }

    function renderizarSidebarPerfiles() {
        const visibles = filtrarPerfilesSidebar();
        contadorPerfilesAccesos.textContent = filtroPerfilesAccesos.value.trim()
            ? visibles.length + " / " + perfiles.length
            : String(perfiles.length);

        listaPerfilesAccesos.innerHTML = "";
        if (visibles.length === 0) {
            const vacio = document.createElement("div");
            vacio.className = "text-center text-muted small py-4";
            vacio.textContent = perfiles.length === 0
                ? "No hay perfiles registrados."
                : "Sin perfiles que coincidan con la búsqueda.";
            listaPerfilesAccesos.appendChild(vacio);
            return;
        }

        visibles.forEach(perfil => {
            const btn = document.createElement("button");
            btn.type = "button";
            btn.className = "accesos-perfil-item";
            btn.setAttribute("role", "option");
            btn.dataset.codigo = perfil.codigo;

            const seleccionado = perfil.codigo === codigoSeleccionado;
            if (seleccionado) {
                btn.classList.add("active");
            }
            if (!perfil.activo) {
                btn.classList.add("inactivo");
            }
            btn.setAttribute("aria-selected", seleccionado ? "true" : "false");

            const izq = document.createElement("div");
            izq.className = "accesos-perfil-info";

            const filaTop = document.createElement("div");
            filaTop.className = "d-flex align-items-center flex-wrap";

            const spanCod = document.createElement("span");
            spanCod.className = "codigo mr-2";
            spanCod.textContent = perfil.codigo;
            filaTop.appendChild(spanCod);

            const strongNombre = document.createElement("strong");
            strongNombre.className = "accesos-perfil-nombre";
            strongNombre.textContent = perfil.nombre || "";
            filaTop.appendChild(strongNombre);

            if (perfil.protegido) {
                const iconoLock = document.createElement("i");
                iconoLock.className = "bi bi-lock-fill text-warning ml-1";
                iconoLock.title = "Perfil protegido del sistema";
                filaTop.appendChild(iconoLock);
            }

            izq.appendChild(filaTop);

            if (!perfil.activo) {
                const tagInactivo = document.createElement("small");
                tagInactivo.className = "text-danger d-block mt-1";
                tagInactivo.innerHTML = '<i class="bi bi-x-circle mr-1"></i>Inactivo';
                izq.appendChild(tagInactivo);
            }

            const badgeOpc = document.createElement("span");
            badgeOpc.className = "badge-opciones-perfil";
            const totalOpc = typeof perfil.opcionesAsignadas === "number" ? perfil.opcionesAsignadas : 0;
            badgeOpc.textContent = totalOpc + (totalOpc === 1 ? " opción" : " opciones");
            badgeOpc.title = totalOpc + " opciones vigentes asignadas";

            btn.appendChild(izq);
            btn.appendChild(badgeOpc);

            btn.addEventListener("click", async () => {
                if (guardando || confirmandoDescarte) {
                    return;
                }
                if (perfil.codigo === codigoSeleccionado) {
                    return;
                }
                const confirmado = await confirmarDescartarCambios(
                    "Tiene cambios sin guardar en el perfil " + codigoSeleccionado +
                    ". ¿Desea descartarlos y cambiar al perfil " + perfil.codigo + "?"
                );
                if (!confirmado || guardando) {
                    return;
                }
                seleccionarPerfil(perfil.codigo, false);
            });

            listaPerfilesAccesos.appendChild(btn);
        });
    }

    // ------------------------------------------------------------------
    // Agrupación dinámica modulo -> operacion y filtrado de opciones
    // ------------------------------------------------------------------
    function obtenerOpcionesVisibles() {
        const termino = normalizarTexto(filtroOpcionesAccesos.value);
        if (!termino) {
            return opcionesActuales;
        }
        return opcionesActuales.filter(op => {
            return normalizarTexto(op.codigoOpcion).includes(termino)
                || normalizarTexto(op.nombre).includes(termino)
                || normalizarTexto(op.descripcion).includes(termino)
                || normalizarTexto(op.modulo).includes(termino)
                || normalizarTexto(op.operacion).includes(termino)
                || normalizarTexto(op.codigoSistema).includes(termino)
                || normalizarTexto(op.nombreSistema).includes(termino);
        });
    }

    const ORDEN_MODULOS = [
        "Archivo",
        "Personal",
        "Finanzas",
        "Seguridad",
        "Gestión Hospitalaria"
    ];

    const ORDEN_OPERACIONES = [
        "Adm. Tablas Básicas",
        "Procesos",
        "Reportes"
    ];

    const ORDEN_OPCIONES = [
        "IMP", "EXP",
        "DEP", "CAR", "EMP", "RDP", "RCA", "RPE",
        "BCO", "PCU", "PAC", "RPA", "EFA", "RFI",
        "SIS", "USU", "PER", "OPC", "CCP", "AUP", "AOP", "RSE",
        "HOS", "ESP", "AGE", "RGH"
    ];

    function posicionEnOrden(orden, valor) {
        const idx = orden.indexOf(valor);
        return idx < 0 ? orden.length : idx;
    }

    function agruparOpciones(lista) {
        const ordenadas = lista.slice().sort((a, b) => {
            const modA = (a.modulo || "Otros").trim() || "Otros";
            const modB = (b.modulo || "Otros").trim() || "Otros";
            const cmpMod = posicionEnOrden(ORDEN_MODULOS, modA) - posicionEnOrden(ORDEN_MODULOS, modB);
            if (cmpMod !== 0) {
                return cmpMod;
            }
            const cmpModTxt = modA.localeCompare(modB, "es");
            if (cmpModTxt !== 0) {
                return cmpModTxt;
            }

            const opA = (a.operacion || "Otros").trim() || "Otros";
            const opB = (b.operacion || "Otros").trim() || "Otros";
            const cmpOp = posicionEnOrden(ORDEN_OPERACIONES, opA) - posicionEnOrden(ORDEN_OPERACIONES, opB);
            if (cmpOp !== 0) {
                return cmpOp;
            }
            const cmpOpTxt = opA.localeCompare(opB, "es");
            if (cmpOpTxt !== 0) {
                return cmpOpTxt;
            }

            const codA = (a.codigoOpcion || "").trim().toUpperCase();
            const codB = (b.codigoOpcion || "").trim().toUpperCase();
            const cmpCod = posicionEnOrden(ORDEN_OPCIONES, codA) - posicionEnOrden(ORDEN_OPCIONES, codB);
            if (cmpCod !== 0) {
                return cmpCod;
            }
            return (a.nombre || codA).localeCompare(b.nombre || codB, "es");
        });

        const mapaModulos = new Map();
        ordenadas.forEach(op => {
            const nombreModulo = (op.modulo || "Otros").trim() || "Otros";
            const nombreOperacion = (op.operacion || "Otros").trim() || "Otros";

            if (!mapaModulos.has(nombreModulo)) {
                mapaModulos.set(nombreModulo, new Map());
            }
            const mapaOperaciones = mapaModulos.get(nombreModulo);
            if (!mapaOperaciones.has(nombreOperacion)) {
                mapaOperaciones.set(nombreOperacion, []);
            }
            mapaOperaciones.get(nombreOperacion).push(op);
        });
        return mapaModulos;
    }

    // ------------------------------------------------------------------
    // Renderizado de cabecera, botones y árbol colapsable
    // ------------------------------------------------------------------
    function actualizarCabeceraYControles() {
        const cargado = Boolean(perfilActualDto && codigoCargado && codigoCargado === codigoSeleccionado);
        const protegido = esProtegido();
        const inactivo = esInactivo();
        const editable = esEditable();
        const totalOpciones = opcionesActuales.length;
        const totalSeleccionadas = protegido ? totalOpciones : seleccionActual.size;
        const cambios = contarCambiosPendientes();

        if (!cargado) {
            codigoPerfilAccesos.classList.add("d-none");
            badgeProtegidoAccesos.classList.add("d-none");
            estadoPerfilAccesos.classList.add("d-none");
            badgeCambiosAccesos.classList.add("d-none");
            alertaPerfilProtegidoAccesos.classList.add("d-none");
            alertaPerfilInactivoAccesos.classList.add("d-none");

            btnRecargarAccesos.disabled = guardando || cargando || !codigoSeleccionado;
            inputAmbitoAccesos.disabled = true;
            btnMarcarVisibles.disabled = true;
            btnDesmarcarVisibles.disabled = true;
            btnExpandirArbol.disabled = true;
            btnColapsarArbol.disabled = true;

            btnRestablecerAccesos.classList.remove("d-none");
            btnRestablecerAccesos.disabled = true;
            btnGuardarAccesos.classList.remove("d-none");
            btnGuardarAccesos.disabled = true;
            badgeAccesosTab.textContent = "0";
            return;
        }

        codigoPerfilAccesos.textContent = perfilActualDto.codigoPerfil;
        codigoPerfilAccesos.classList.remove("d-none");
        tituloPerfilAccesos.textContent = perfilActualDto.nombrePerfil || perfilActualDto.codigoPerfil;

        badgeProtegidoAccesos.classList.toggle("d-none", !protegido);

        estadoPerfilAccesos.classList.remove("d-none", "estado-activo", "estado-inactivo");
        if (perfilActualDto.activo) {
            estadoPerfilAccesos.classList.add("estado-activo");
            estadoPerfilAccesos.innerHTML = '<i class="bi bi-check-circle mr-1"></i>Activo';
        } else {
            estadoPerfilAccesos.classList.add("estado-inactivo");
            estadoPerfilAccesos.innerHTML = '<i class="bi bi-x-circle mr-1"></i>Inactivo';
        }

        resumenOpcionesAccesos.textContent = protegido
            ? totalOpciones + " de " + totalOpciones + " opciones activas habilitadas (acceso completo del sistema)."
            : totalSeleccionadas + " de " + totalOpciones + " opciones seleccionadas.";

        badgeAccesosTab.textContent = String(totalSeleccionadas);

        alertaPerfilProtegidoAccesos.classList.toggle("d-none", !protegido);
        alertaPerfilInactivoAccesos.classList.toggle("d-none", !inactivo);

        badgeCambiosAccesos.classList.toggle("d-none", !editable || cambios === 0);
        if (cambios > 0) {
            badgeCambiosAccesos.textContent = cambios === 1 ? "1 cambio sin guardar" : cambios + " cambios sin guardar";
        }

        const visibles = obtenerOpcionesVisibles();
        const bloqueado = guardando || cargando || !editable;
        btnRecargarAccesos.disabled = guardando || cargando;
        inputAmbitoAccesos.disabled = bloqueado;
        btnMarcarVisibles.disabled = bloqueado || visibles.length === 0;
        btnDesmarcarVisibles.disabled = bloqueado || visibles.length === 0;
        btnExpandirArbol.disabled = totalOpciones === 0;
        btnColapsarArbol.disabled = totalOpciones === 0;

        if (protegido) {
            // Perfil ADM: sin botón Guardar cambios ni Restablecer
            btnGuardarAccesos.classList.add("d-none");
            btnRestablecerAccesos.classList.add("d-none");
            estadoCambiosAccesos.innerHTML =
                '<i class="bi bi-lock-fill mr-1"></i>Perfil protegido en modo solo lectura. Las nuevas opciones se conceden automáticamente a <code>ADM</code>.';
        } else {
            btnGuardarAccesos.classList.remove("d-none");
            btnRestablecerAccesos.classList.remove("d-none");
            btnGuardarAccesos.disabled = bloqueado;
            btnRestablecerAccesos.disabled = bloqueado || cambios === 0;

            if (inactivo) {
                estadoCambiosAccesos.textContent = "Perfil inactivo: edición de accesos deshabilitada.";
            } else if (cambios > 0) {
                estadoCambiosAccesos.textContent =
                    (cambios === 1 ? "Hay 1 cambio pendiente" : "Hay " + cambios + " cambios pendientes") +
                    " por guardar en SEOXP_OPCPER.";
            } else {
                estadoCambiosAccesos.innerHTML =
                    "Los retiros conservan el historial en <code>SEOXP_OPCPER</code> (<code>SEOXP_VIGENT = 0</code>).";
            }
        }
    }

    function renderizarArbolOpciones() {
        const cargado = Boolean(perfilActualDto && codigoCargado && codigoCargado === codigoSeleccionado);
        actualizarCabeceraYControles();

        if (!cargado) {
            return;
        }

        const visibles = obtenerOpcionesVisibles();
        contenedorArbolAccesos.innerHTML = "";

        if (opcionesActuales.length === 0) {
            const vacio = document.createElement("div");
            vacio.className = "text-center text-muted py-5";
            vacio.textContent = "No existen opciones activas registradas en SEOPC_OPCION.";
            contenedorArbolAccesos.appendChild(vacio);
            return;
        }

        if (visibles.length === 0) {
            const sinMatch = document.createElement("div");
            sinMatch.className = "text-center text-muted py-5";
            sinMatch.textContent = "No hay opciones que coincidan con la búsqueda.";
            contenedorArbolAccesos.appendChild(sinMatch);
            return;
        }

        const protegido = esProtegido();
        const editable = esEditable();
        const deshabilitado = guardando || cargando || !editable;
        const arbol = agruparOpciones(visibles);

        arbol.forEach((mapaOperaciones, nombreModulo) => {
            const opcionesDelModulo = [];
            mapaOperaciones.forEach(listaOps => {
                listaOps.forEach(op => opcionesDelModulo.push(op));
            });

            const marcadasModulo = protegido
                ? opcionesDelModulo.length
                : opcionesDelModulo.filter(op => seleccionActual.has(op.codigoOpcion)).length;
            const todasMarcadas = opcionesDelModulo.length > 0 && marcadasModulo === opcionesDelModulo.length;
            const algunasMarcadas = marcadasModulo > 0 && marcadasModulo < opcionesDelModulo.length;
            const colapsado = modulosColapsados.has(nombreModulo);

            const cardModulo = document.createElement("div");
            cardModulo.className = "accesos-modulo";

            // Cabecera del módulo
            const cabecera = document.createElement("div");
            cabecera.className = "accesos-modulo-cabecera";

            const izq = document.createElement("div");
            izq.className = "d-flex align-items-center flex-fill min-w-0";

            const chkModulo = document.createElement("input");
            chkModulo.type = "checkbox";
            chkModulo.className = "accesos-checkbox mr-2";
            chkModulo.checked = protegido ? true : todasMarcadas;
            chkModulo.indeterminate = !protegido && algunasMarcadas;
            chkModulo.disabled = deshabilitado;
            chkModulo.title = "Seleccionar o desmarcar todo el módulo " + nombreModulo;
            chkModulo.setAttribute("aria-label", "Seleccionar módulo " + nombreModulo);
            chkModulo.addEventListener("change", () => {
                if (deshabilitado) {
                    return;
                }
                const marcar = chkModulo.checked;
                opcionesDelModulo.forEach(op => {
                    if (marcar) {
                        seleccionActual.add(op.codigoOpcion);
                    } else {
                        seleccionActual.delete(op.codigoOpcion);
                    }
                });
                renderizarArbolOpciones();
            });
            izq.appendChild(chkModulo);

            const btnToggle = document.createElement("button");
            btnToggle.type = "button";
            btnToggle.className = "accesos-modulo-toggle";
            btnToggle.setAttribute("aria-expanded", colapsado ? "false" : "true");
            btnToggle.innerHTML =
                '<i class="bi ' + (colapsado ? "bi-chevron-right" : "bi-chevron-down") + ' mr-2"></i>';
            const spanModNombre = document.createElement("span");
            spanModNombre.textContent = nombreModulo;
            btnToggle.appendChild(spanModNombre);
            btnToggle.addEventListener("click", () => {
                if (modulosColapsados.has(nombreModulo)) {
                    modulosColapsados.delete(nombreModulo);
                } else {
                    modulosColapsados.add(nombreModulo);
                }
                renderizarArbolOpciones();
            });
            izq.appendChild(btnToggle);

            const badgeMod = document.createElement("span");
            badgeMod.className = "badge badge-pill badge-tab ml-2";
            badgeMod.textContent = marcadasModulo + " / " + opcionesDelModulo.length;

            cabecera.appendChild(izq);
            cabecera.appendChild(badgeMod);
            cardModulo.appendChild(cabecera);

            // Cuerpo del módulo (operaciones -> opciones)
            if (!colapsado) {
                const cuerpo = document.createElement("div");
                cuerpo.className = "accesos-modulo-cuerpo";

                mapaOperaciones.forEach((listaOps, nombreOperacion) => {
                    const grupoOp = document.createElement("div");
                    grupoOp.className = "accesos-operacion";

                    const tituloOp = document.createElement("div");
                    tituloOp.className = "accesos-operacion-titulo";
                    const spanTituloOp = document.createElement("span");
                    spanTituloOp.textContent = nombreOperacion;
                    const smallCantOp = document.createElement("small");
                    const marcadasOp = protegido
                        ? listaOps.length
                        : listaOps.filter(o => seleccionActual.has(o.codigoOpcion)).length;
                    smallCantOp.textContent = marcadasOp + "/" + listaOps.length;
                    tituloOp.appendChild(spanTituloOp);
                    tituloOp.appendChild(smallCantOp);
                    grupoOp.appendChild(tituloOp);

                    listaOps.forEach(op => {
                        const marcada = protegido ? true : seleccionActual.has(op.codigoOpcion);
                        const item = document.createElement("label");
                        item.className = "accesos-opcion-item";
                        if (marcada) {
                            item.classList.add("seleccionada");
                        }
                        if (deshabilitado) {
                            item.classList.add("solo-lectura");
                        }

                        const chk = document.createElement("input");
                        chk.type = "checkbox";
                        chk.className = "accesos-checkbox";
                        chk.value = op.codigoOpcion;
                        chk.checked = marcada;
                        chk.disabled = deshabilitado;
                        chk.addEventListener("change", () => {
                            if (deshabilitado) {
                                return;
                            }
                            if (chk.checked) {
                                seleccionActual.add(op.codigoOpcion);
                            } else {
                                seleccionActual.delete(op.codigoOpcion);
                            }
                            renderizarArbolOpciones();
                        });

                        const contenido = document.createElement("div");
                        contenido.className = "accesos-opcion-contenido";

                        const lineaPrincipal = document.createElement("div");
                        lineaPrincipal.className = "d-flex flex-wrap align-items-center";

                        const spanCodigo = document.createElement("span");
                        spanCodigo.className = "codigo accesos-opcion-codigo mr-2";
                        spanCodigo.textContent = op.codigoOpcion;
                        lineaPrincipal.appendChild(spanCodigo);

                        const strongNombre = document.createElement("strong");
                        strongNombre.className = "accesos-opcion-nombre mr-2";
                        strongNombre.textContent = op.nombre || op.codigoOpcion;
                        lineaPrincipal.appendChild(strongNombre);

                        if (op.codigoSistema || op.nombreSistema) {
                            const badgeSis = document.createElement("span");
                            badgeSis.className = "accesos-badge-sistema";
                            badgeSis.textContent = op.nombreSistema || op.codigoSistema;
                            lineaPrincipal.appendChild(badgeSis);
                        }

                        contenido.appendChild(lineaPrincipal);

                        if (op.descripcion) {
                            const desc = document.createElement("small");
                            desc.className = "text-muted d-block mt-1";
                            desc.textContent = op.descripcion;
                            contenido.appendChild(desc);
                        }

                        if (op.asignada && (op.fechaAsignacion || op.ambito)) {
                            const meta = document.createElement("small");
                            meta.className = "accesos-opcion-meta d-block mt-1";
                            const partes = [];
                            const fechaFmt = formatearFecha(op.fechaAsignacion);
                            if (fechaFmt) {
                                partes.push("Asignada: " + fechaFmt);
                            }
                            if (op.ambito) {
                                partes.push("Ámbito: " + op.ambito);
                            }
                            meta.textContent = partes.join(" · ");
                            contenido.appendChild(meta);
                        }

                        item.appendChild(chk);
                        item.appendChild(contenido);
                        grupoOp.appendChild(item);
                    });

                    cuerpo.appendChild(grupoOp);
                });

                cardModulo.appendChild(cuerpo);
            }

            contenedorArbolAccesos.appendChild(cardModulo);
        });
    }

    // ------------------------------------------------------------------
    // Carga y guardado vía API REST (/api/perfiles/{codigo}/opciones)
    // ------------------------------------------------------------------
    function mostrarEstadoCargaArbol(mensaje) {
        contenedorArbolAccesos.innerHTML = "";
        const div = document.createElement("div");
        div.className = "text-center text-muted py-5";
        div.textContent = mensaje;
        contenedorArbolAccesos.appendChild(div);
    }

    function aplicarAccesosDto(dto, codigo) {
        solicitudSeq++;
        cargando = false;
        codigoCargado = codigo || (dto && dto.codigoPerfil) || codigoSeleccionado;
        perfilActualDto = dto;
        opcionesActuales = dto && Array.isArray(dto.opciones) ? dto.opciones : [];

        seleccionInicial = new Set();
        seleccionActual = new Set();
        opcionesActuales.forEach(op => {
            if (dto && dto.protegido) {
                seleccionInicial.add(op.codigoOpcion);
                seleccionActual.add(op.codigoOpcion);
            } else if (op.asignada) {
                seleccionInicial.add(op.codigoOpcion);
                seleccionActual.add(op.codigoOpcion);
            }
        });

        renderizarSidebarPerfiles();
        renderizarArbolOpciones();
    }

    async function cargarAccesosDelPerfil(codigo) {
        const seq = ++solicitudSeq;
        if (!codigo) {
            cargando = false;
            codigoCargado = "";
            perfilActualDto = null;
            opcionesActuales = [];
            seleccionInicial = new Set();
            seleccionActual = new Set();
            tituloPerfilAccesos.textContent = "Seleccione un perfil";
            resumenOpcionesAccesos.textContent = "Elija un perfil en el panel izquierdo para cargar el catálogo de opciones activas.";
            mostrarEstadoCargaArbol("Seleccione un perfil para visualizar sus opciones disponibles.");
            actualizarCabeceraYControles();
            return;
        }

        cargando = true;
        if (codigo !== codigoCargado) {
            codigoCargado = "";
            perfilActualDto = null;
            opcionesActuales = [];
            seleccionInicial = new Set();
            seleccionActual = new Set();
            tituloPerfilAccesos.textContent = "Cargando perfil " + codigo + "...";
            resumenOpcionesAccesos.textContent = "Consultando catálogo de opciones activas...";
            mostrarEstadoCargaArbol("Cargando opciones del perfil " + codigo + "...");
            actualizarCabeceraYControles();
        } else {
            renderizarArbolOpciones();
        }

        try {
            const respuesta = await fetch(API_PERFILES + "/" + encodeURIComponent(codigo) + "/opciones");
            if (respuesta.status === 401) {
                redirigirLogin();
                return;
            }
            if (codigo !== codigoSeleccionado || seq !== solicitudSeq) {
                return;
            }
            if (!respuesta.ok) {
                const mensaje = await leerMensaje(respuesta, "No se pudieron consultar los accesos del perfil.");
                if (codigo !== codigoSeleccionado || seq !== solicitudSeq) {
                    return;
                }
                if (codigoCargado !== codigo) {
                    tituloPerfilAccesos.textContent = "Error al cargar " + codigo;
                    resumenOpcionesAccesos.textContent = mensaje;
                    mostrarEstadoCargaArbol("No se pudieron cargar las opciones del perfil.");
                    actualizarCabeceraYControles();
                }
                mostrarError(mensaje);
                return;
            }

            const dto = await respuesta.json();
            if (codigo !== codigoSeleccionado || seq !== solicitudSeq) {
                return;
            }
            aplicarAccesosDto(dto, codigo);
        } catch (e) {
            if (codigo !== codigoSeleccionado || seq !== solicitudSeq) {
                return;
            }
            if (codigoCargado !== codigo) {
                tituloPerfilAccesos.textContent = "Error de conexión";
                resumenOpcionesAccesos.textContent = "No fue posible consultar los accesos del perfil.";
                mostrarEstadoCargaArbol("Error de conexión al consultar los accesos del perfil.");
                actualizarCabeceraYControles();
            }
            mostrarError("Error de conexión al consultar los accesos del perfil.");
        } finally {
            if (seq === solicitudSeq && codigo === codigoSeleccionado) {
                cargando = false;
                renderizarArbolOpciones();
            }
        }
    }

    function seleccionarPerfil(codigo, forzarRecarga) {
        if (!codigo) {
            return;
        }
        const cambioPerfil = codigo !== codigoSeleccionado;
        if (cambioPerfil) {
            inputAmbitoAccesos.value = "";
        }
        codigoSeleccionado = codigo;
        renderizarSidebarPerfiles();
        if (cambioPerfil || forzarRecarga || codigoCargado !== codigo) {
            cargarAccesosDelPerfil(codigo);
        }
    }

    async function cargarPerfilesFallback() {
        try {
            const respuesta = await fetch(API_PERFILES);
            if (respuesta.status === 401) {
                redirigirLogin();
                return;
            }
            if (!respuesta.ok) {
                return;
            }
            const datos = await respuesta.json();
            if (Array.isArray(datos)) {
                perfiles = datos;
                renderizarSidebarPerfiles();
            }
        } catch (e) {
            // perfiles.js gestiona el aviso global de conexión
        }
    }

    async function guardarAccesos() {
        const codigoObjetivo = codigoSeleccionado;
        if (guardando || cargando || !codigoObjetivo || !perfilActualDto || codigoCargado !== codigoObjetivo) {
            return;
        }
        if (perfilActualDto.protegido) {
            mostrarError("No se pueden modificar los accesos del perfil ADM: es un perfil protegido del sistema.");
            return;
        }
        if (!perfilActualDto.activo) {
            mostrarError("No se pueden modificar los accesos de un perfil inactivo.");
            return;
        }

        const ambitoTexto = (inputAmbitoAccesos.value || "").trim();
        if (ambitoTexto.length > 255) {
            mostrarError("El ámbito de asignación no puede superar los 255 caracteres.");
            return;
        }

        const codigosOpcion = opcionesActuales
            .filter(op => seleccionActual.has(op.codigoOpcion))
            .map(op => op.codigoOpcion);

        const textoOriginalBtn = btnGuardarAccesos.innerHTML;
        guardando = true;
        btnGuardarAccesos.innerHTML = '<i class="bi bi-hourglass-split mr-1"></i>Guardando...';
        renderizarArbolOpciones();

        try {
            const respuesta = await fetch(API_PERFILES + "/" + encodeURIComponent(codigoObjetivo) + "/opciones", {
                method: "PUT",
                headers: {"Content-Type": "application/json"},
                body: JSON.stringify({
                    codigosOpcion: codigosOpcion,
                    ambito: ambitoTexto === "" ? null : ambitoTexto
                })
            });

            if (respuesta.status === 401) {
                redirigirLogin();
                return;
            }
            if (!respuesta.ok) {
                mostrarError(await leerMensaje(respuesta, "No se pudieron guardar los accesos del perfil."));
                return;
            }

            const dtoActualizado = await respuesta.json();

            // Actualización optimista del contador local del sidebar
            const asignadasNuevas = dtoActualizado && Array.isArray(dtoActualizado.opciones)
                ? dtoActualizado.opciones.filter(o => o.asignada).length
                : codigosOpcion.length;
            perfiles = perfiles.map(p => p.codigo === codigoObjetivo
                ? Object.assign({}, p, {opcionesAsignadas: asignadasNuevas})
                : p
            );

            if (codigoObjetivo === codigoSeleccionado) {
                aplicarAccesosDto(dtoActualizado, codigoObjetivo);
            } else {
                renderizarSidebarPerfiles();
            }

            window.dispatchEvent(new CustomEvent("sigh:accesos-guardados", {
                detail: {codigoPerfil: codigoObjetivo}
            }));

            mostrarExitoToast("Accesos del perfil " + codigoObjetivo + " guardados");
        } catch (e) {
            mostrarError("Error de conexión al guardar los accesos del perfil.");
        } finally {
            guardando = false;
            btnGuardarAccesos.innerHTML = textoOriginalBtn;
            renderizarArbolOpciones();
        }
    }

    // ------------------------------------------------------------------
    // Eventos de UI
    // ------------------------------------------------------------------
    filtroPerfilesAccesos.addEventListener("input", renderizarSidebarPerfiles);
    btnLimpiarFiltroPerfilesAccesos.addEventListener("click", () => {
        filtroPerfilesAccesos.value = "";
        renderizarSidebarPerfiles();
        filtroPerfilesAccesos.focus();
    });

    filtroOpcionesAccesos.addEventListener("input", renderizarArbolOpciones);
    btnLimpiarFiltroOpciones.addEventListener("click", () => {
        filtroOpcionesAccesos.value = "";
        renderizarArbolOpciones();
        filtroOpcionesAccesos.focus();
    });

    btnRecargarAccesos.addEventListener("click", async () => {
        if (guardando || cargando || confirmandoDescarte || !codigoSeleccionado) {
            return;
        }
        const confirmado = await confirmarDescartarCambios(
            "Tiene cambios sin guardar en el perfil " + codigoSeleccionado +
            ". Si actualiza ahora, se descartarán."
        );
        if (!confirmado || guardando || cargando) {
            return;
        }
        cargarAccesosDelPerfil(codigoSeleccionado);
    });

    btnMarcarVisibles.addEventListener("click", () => {
        if (guardando || cargando || !esEditable()) {
            return;
        }
        obtenerOpcionesVisibles().forEach(op => seleccionActual.add(op.codigoOpcion));
        renderizarArbolOpciones();
    });

    btnDesmarcarVisibles.addEventListener("click", () => {
        if (guardando || cargando || !esEditable()) {
            return;
        }
        obtenerOpcionesVisibles().forEach(op => seleccionActual.delete(op.codigoOpcion));
        renderizarArbolOpciones();
    });

    btnExpandirArbol.addEventListener("click", () => {
        modulosColapsados.clear();
        renderizarArbolOpciones();
    });

    btnColapsarArbol.addEventListener("click", () => {
        const arbol = agruparOpciones(opcionesActuales);
        modulosColapsados = new Set(arbol.keys());
        renderizarArbolOpciones();
    });

    btnRestablecerAccesos.addEventListener("click", () => {
        if (guardando || cargando || !esEditable()) {
            return;
        }
        seleccionActual = new Set(seleccionInicial);
        renderizarArbolOpciones();
    });

    btnGuardarAccesos.addEventListener("click", guardarAccesos);

    // ------------------------------------------------------------------
    // Sincronización con perfiles.js vía CustomEvent
    // ------------------------------------------------------------------
    window.addEventListener("sigh:perfiles-actualizados", evento => {
        const lista = evento && evento.detail && Array.isArray(evento.detail.perfiles)
            ? evento.detail.perfiles
            : [];
        perfiles = lista.slice();
        renderizarSidebarPerfiles();

        if (codigoSeleccionado && !guardando) {
            const perfilActualizado = perfiles.find(p => p.codigo === codigoSeleccionado);
            if (!perfilActualizado) {
                codigoSeleccionado = "";
                inputAmbitoAccesos.value = "";
                cargarAccesosDelPerfil("");
                return;
            }
            if (perfilActualDto) {
                const cambioActivo = Boolean(perfilActualDto.activo) !== Boolean(perfilActualizado.activo);
                const cambioNombre = (perfilActualDto.nombrePerfil || "") !== (perfilActualizado.nombre || "");
                if (cambioActivo) {
                    const habiaCambios = contarCambiosPendientes() > 0;
                    if (!perfilActualizado.activo) {
                        cargarAccesosDelPerfil(codigoSeleccionado);
                        if (habiaCambios) {
                            Swal.fire({
                                icon: "info",
                                titleText: "Cambios descartados",
                                text: "El perfil " + codigoSeleccionado + " pasó a estado inactivo; se descartaron los cambios sin guardar.",
                                confirmButtonColor: "#127c78"
                            });
                        }
                    } else if (!habiaCambios) {
                        cargarAccesosDelPerfil(codigoSeleccionado);
                    }
                } else if (cambioNombre) {
                    perfilActualDto = Object.assign({}, perfilActualDto, {
                        nombrePerfil: perfilActualizado.nombre || ""
                    });
                    actualizarCabeceraYControles();
                }
            }
        } else if (paneAccesos.classList.contains("active") && !codigoSeleccionado && perfiles.length > 0) {
            const inicial = perfiles.find(p => p.activo) || perfiles[0];
            seleccionarPerfil(inicial.codigo, true);
        }
    });

    window.addEventListener("sigh:abrir-accesos-perfil", async evento => {
        const codigoSolicitado = evento && evento.detail && evento.detail.codigo
            ? String(evento.detail.codigo).trim()
            : "";

        if (perfiles.length === 0) {
            await cargarPerfilesFallback();
        }

        if (codigoSolicitado) {
            if (codigoSolicitado === codigoSeleccionado && codigoCargado === codigoSeleccionado) {
                if (contarCambiosPendientes() > 0) {
                    return;
                }
                if (!guardando && !cargando) {
                    seleccionarPerfil(codigoSolicitado, true);
                }
                return;
            }
            if (codigoSeleccionado && codigoSolicitado !== codigoSeleccionado) {
                const confirmado = await confirmarDescartarCambios(
                    "Tiene cambios sin guardar en el perfil " + codigoSeleccionado +
                    ". ¿Desea descartarlos y abrir el perfil " + codigoSolicitado + "?"
                );
                if (!confirmado || guardando) {
                    return;
                }
            }
            seleccionarPerfil(codigoSolicitado, true);
            return;
        }

        if (codigoSeleccionado && perfiles.some(p => p.codigo === codigoSeleccionado)) {
            if (codigoCargado === codigoSeleccionado && contarCambiosPendientes() > 0) {
                return;
            }
            if (!guardando && !cargando) {
                seleccionarPerfil(codigoSeleccionado, true);
            }
            return;
        }

        if (perfiles.length > 0) {
            const inicial = perfiles.find(p => p.activo) || perfiles[0];
            seleccionarPerfil(inicial.codigo, true);
        } else {
            cargarAccesosDelPerfil("");
        }
    });
})();
