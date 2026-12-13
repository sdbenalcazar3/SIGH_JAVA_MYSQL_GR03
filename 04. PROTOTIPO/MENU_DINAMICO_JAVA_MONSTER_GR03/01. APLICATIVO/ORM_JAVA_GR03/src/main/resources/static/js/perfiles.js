(() => {
    "use strict";

    const ctx = document.body.dataset.ctx || "";
    const usuarioSesion = (document.body.dataset.usuarioSesion || "").trim().toUpperCase();
    const tabInicial = (document.body.dataset.tabInicial || "").trim();
    const API = ctx + "/api/perfiles";

    const paneGestion = document.getElementById("paneGestion");
    const paneAsignacion = document.getElementById("paneAsignacion");
    const paneAccesos = document.getElementById("paneAccesos");
    const puedeGestionar = Boolean(paneGestion);
    const puedeAsignar = Boolean(paneAsignacion);
    const puedeAccesos = Boolean(paneAccesos);

    // Indicadores y pestañas
    const totalPerfiles = document.getElementById("totalPerfiles");
    const totalPerfilesActivos = document.getElementById("totalPerfilesActivos");
    const totalUsuariosAsignados = document.getElementById("totalUsuariosAsignados");
    const badgeTotalPerfiles = document.getElementById("badgeTotalPerfiles");
    const badgeAsignadosTab = document.getElementById("badgeAsignadosTab");
    const btnNuevoPerfil = document.getElementById("btnNuevoPerfil");

    // Sub-tab 1: Gestión de Perfiles
    const filtroTextoPerfil = document.getElementById("filtroTextoPerfil");
    const filtroEstadoPerfil = document.getElementById("filtroEstadoPerfil");
    const btnLimpiarFiltrosPerfil = document.getElementById("btnLimpiarFiltrosPerfil");
    const contadorResultadosPerfiles = document.getElementById("contadorResultadosPerfiles");
    const cuerpoTablaPerfiles = document.getElementById("cuerpoTablaPerfiles");

    const formPerfil = document.getElementById("formPerfil");
    const tituloFormPerfil = document.getElementById("tituloFormPerfil");
    const codigoPerfil = document.getElementById("codigoPerfil");
    const ayudaCodigoPerfil = document.getElementById("ayudaCodigoPerfil");
    const nombrePerfil = document.getElementById("nombrePerfil");
    const descripcionPerfil = document.getElementById("descripcionPerfil");
    const observacionesPerfil = document.getElementById("observacionesPerfil");
    const btnGuardarPerfil = document.getElementById("btnGuardarPerfil");
    const btnLimpiarFormPerfil = document.getElementById("btnLimpiarFormPerfil");

    // Sub-tab 2: Asignación de Usuarios (dual-list)
    const selectorPerfilAsignacion = document.getElementById("selectorPerfilAsignacion");
    const inputAmbitoAsignacion = document.getElementById("inputAmbitoAsignacion");
    const btnRecargarAsignacion = document.getElementById("btnRecargarAsignacion");
    const infoPerfilSeleccionado = document.getElementById("infoPerfilSeleccionado");
    const alertaPerfilInactivo = document.getElementById("alertaPerfilInactivo");
    const filtroBuscarUsuarios = document.getElementById("filtroBuscarUsuarios");
    const btnLimpiarBusquedaUsuarios = document.getElementById("btnLimpiarBusquedaUsuarios");

    const lstDisponibles = document.getElementById("lstDisponibles");
    const lstAsignados = document.getElementById("lstAsignados");
    const contadorDisponibles = document.getElementById("contadorDisponibles");
    const contadorAsignados = document.getElementById("contadorAsignados");
    const btnAsignarSeleccionados = document.getElementById("btnAsignarSeleccionados");
    const btnAsignarTodos = document.getElementById("btnAsignarTodos");
    const btnRetirarSeleccionados = document.getElementById("btnRetirarSeleccionados");
    const btnRetirarTodos = document.getElementById("btnRetirarTodos");

    // Estado interno
    let perfilesGlobales = [];
    let perfilesPorEstado = [];
    let codigoEditando = null;

    let codigoPerfilAsignacion = "";
    let codigoPerfilMostrado = "";
    let solicitudCargaUsuariosSeq = 0;
    let disponiblesActuales = [];
    let asignadosActuales = [];
    let disponiblesVisibles = [];
    let asignadosVisibles = [];
    let operacionEnCurso = false;

    // ------------------------------------------------------------------
    // Navegación de sub-tabs Bootstrap 4 en Vanilla JS (sin jQuery)
    // ------------------------------------------------------------------
    function activarPestana(selectorPane, opciones) {
        if (!selectorPane || !document.querySelector(selectorPane)) {
            return;
        }
        const enlaces = document.querySelectorAll('#tabPerfiles [data-toggle="tab"]');
        const paneles = document.querySelectorAll("#tabPerfilesContent .tab-pane");
        enlaces.forEach(enlace => {
            const activo = enlace.getAttribute("href") === selectorPane;
            enlace.classList.toggle("active", activo);
            enlace.setAttribute("aria-selected", activo ? "true" : "false");
        });
        paneles.forEach(panel => {
            const activo = ("#" + panel.id) === selectorPane;
            panel.classList.toggle("active", activo);
            panel.classList.toggle("show", activo);
        });

        if (selectorPane === "#paneAsignacion" && puedeAsignar) {
            prepararPestanaAsignacion();
        } else if (selectorPane === "#paneAccesos" && puedeAccesos) {
            window.dispatchEvent(new CustomEvent("sigh:abrir-accesos-perfil", {
                detail: {codigo: opciones && opciones.codigo ? opciones.codigo : null}
            }));
        }
    }

    document.querySelectorAll('#tabPerfiles [data-toggle="tab"]').forEach(enlace => {
        enlace.addEventListener("click", evento => {
            evento.preventDefault();
            activarPestana(enlace.getAttribute("href"));
        });
    });

    // ------------------------------------------------------------------
    // Utilidades comunes y manejo de respuestas HTTP
    // ------------------------------------------------------------------
    function normalizarEspacios(valor) {
        return (valor || "").trim().replace(/\s+/g, " ");
    }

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

    function buscarPerfilGlobal(codigo) {
        return perfilesGlobales.find(p => p.codigo === codigo) || null;
    }

    // ------------------------------------------------------------------
    // Indicadores KPI y selector de perfiles (Sub-tab 2)
    // ------------------------------------------------------------------
    function actualizarIndicadores() {
        const total = perfilesGlobales.length;
        const activos = perfilesGlobales.filter(p => Boolean(p.activo)).length;
        const asignados = perfilesGlobales.reduce(
            (acum, p) => acum + (typeof p.usuariosAsignados === "number" ? p.usuariosAsignados : 0),
            0
        );

        if (totalPerfiles) {
            totalPerfiles.textContent = String(total);
        }
        if (totalPerfilesActivos) {
            totalPerfilesActivos.textContent = String(activos);
        }
        if (totalUsuariosAsignados) {
            totalUsuariosAsignados.textContent = String(asignados);
        }
        if (badgeTotalPerfiles) {
            badgeTotalPerfiles.textContent = String(total);
        }
    }

    function sincronizarSelectorPerfiles() {
        if (!puedeAsignar || !selectorPerfilAsignacion) {
            return;
        }
        const valorPrevio = codigoPerfilAsignacion || selectorPerfilAsignacion.value;
        selectorPerfilAsignacion.innerHTML = "";

        const optDefault = document.createElement("option");
        optDefault.value = "";
        optDefault.textContent = "-- Seleccione un perfil --";
        selectorPerfilAsignacion.appendChild(optDefault);

        perfilesGlobales.forEach(perfil => {
            const opt = document.createElement("option");
            opt.value = perfil.codigo;
            let etiqueta = perfil.codigo + " - " + perfil.nombre;
            if (perfil.protegido) {
                etiqueta += " [Protegido]";
            }
            if (!perfil.activo) {
                etiqueta += " [Inactivo]";
            }
            opt.textContent = etiqueta;
            selectorPerfilAsignacion.appendChild(opt);
        });

        if (valorPrevio && buscarPerfilGlobal(valorPrevio)) {
            selectorPerfilAsignacion.value = valorPrevio;
            codigoPerfilAsignacion = valorPrevio;
        } else {
            selectorPerfilAsignacion.value = "";
            codigoPerfilAsignacion = "";
        }
        actualizarBannerPerfilSeleccionado();
    }

    // ------------------------------------------------------------------
    // Sub-tab 1: Gestión de Perfiles (CRUD)
    // ------------------------------------------------------------------
    function establecerModoRegistro() {
        if (!formPerfil) {
            return;
        }
        codigoEditando = null;
        formPerfil.reset();
        if (codigoPerfil) {
            codigoPerfil.value = "";
            codigoPerfil.placeholder = "Autogenerado (P01–P99)";
        }
        if (ayudaCodigoPerfil) {
            ayudaCodigoPerfil.textContent = "El servidor genera automáticamente el código correlativo al registrar un nuevo perfil.";
        }
        if (tituloFormPerfil) {
            tituloFormPerfil.textContent = "Registrar perfil";
        }
        if (btnGuardarPerfil) {
            btnGuardarPerfil.innerHTML = '<i class="bi bi-save mr-1"></i>Guardar';
        }
        marcarFilaEnEdicion(null);
    }

    function cargarPerfilEnFormulario(perfil) {
        if (!formPerfil) {
            return;
        }
        if (!perfil || perfil.protegido) {
            mostrarError("El perfil ADM está protegido y no se puede editar.");
            return;
        }
        codigoEditando = perfil.codigo;
        codigoPerfil.value = perfil.codigo;
        ayudaCodigoPerfil.textContent = "El código del perfil no se puede modificar durante la edición.";
        nombrePerfil.value = perfil.nombre || "";
        descripcionPerfil.value = perfil.descripcion || "";
        observacionesPerfil.value = perfil.observaciones || "";
        tituloFormPerfil.textContent = "Editar perfil " + perfil.codigo;
        btnGuardarPerfil.innerHTML = '<i class="bi bi-arrow-repeat mr-1"></i>Actualizar';
        marcarFilaEnEdicion(perfil.codigo);
        nombrePerfil.focus();
    }

    function marcarFilaEnEdicion(codigo) {
        if (!cuerpoTablaPerfiles) {
            return;
        }
        cuerpoTablaPerfiles.querySelectorAll("tr").forEach(tr => {
            tr.classList.toggle("fila-perfil-seleccionada", Boolean(codigo) && tr.dataset.codigo === codigo);
        });
    }

    function filtrarPerfilesPorTexto(lista) {
        const texto = filtroTextoPerfil ? filtroTextoPerfil.value.trim().toLowerCase() : "";
        if (!texto) {
            return lista;
        }
        return lista.filter(p => {
            const codigo = (p.codigo || "").toLowerCase();
            const nombre = (p.nombre || "").toLowerCase();
            const descripcion = (p.descripcion || "").toLowerCase();
            return codigo.includes(texto) || nombre.includes(texto) || descripcion.includes(texto);
        });
    }

    function renderizarTablaPerfiles() {
        if (!puedeGestionar || !cuerpoTablaPerfiles) {
            return;
        }
        const visibles = filtrarPerfilesPorTexto(perfilesPorEstado);
        if (contadorResultadosPerfiles) {
            contadorResultadosPerfiles.textContent =
                "Mostrando " + visibles.length + " de " + perfilesGlobales.length + " perfiles";
        }

        cuerpoTablaPerfiles.innerHTML = "";
        if (visibles.length === 0) {
            const trVacio = document.createElement("tr");
            const tdVacio = document.createElement("td");
            tdVacio.colSpan = 5;
            tdVacio.className = "text-center text-muted";
            tdVacio.textContent = "No hay perfiles que coincidan con los filtros.";
            trVacio.appendChild(tdVacio);
            cuerpoTablaPerfiles.appendChild(trVacio);
            return;
        }

        visibles.forEach(perfil => {
            const tr = document.createElement("tr");
            tr.dataset.codigo = perfil.codigo;
            if (codigoEditando && codigoEditando === perfil.codigo) {
                tr.classList.add("fila-perfil-seleccionada");
            }

            // Columna Código
            const tdCodigo = document.createElement("td");
            const spanCodigo = document.createElement("span");
            spanCodigo.className = "codigo";
            spanCodigo.textContent = perfil.codigo;
            tdCodigo.appendChild(spanCodigo);

            if (perfil.protegido) {
                const badgeProt = document.createElement("span");
                badgeProt.className = "badge-protegido ml-1";
                badgeProt.title = "Perfil protegido del sistema";
                badgeProt.innerHTML = '<i class="bi bi-lock-fill mr-1"></i>Protegido';
                tdCodigo.appendChild(badgeProt);
            }
            tr.appendChild(tdCodigo);

            // Columna Perfil (nombre + descripción)
            const tdPerfil = document.createElement("td");
            const strongNombre = document.createElement("strong");
            strongNombre.textContent = perfil.nombre || "";
            tdPerfil.appendChild(strongNombre);
            if (perfil.descripcion) {
                const smallDesc = document.createElement("small");
                smallDesc.className = "d-block text-muted";
                smallDesc.textContent = perfil.descripcion;
                tdPerfil.appendChild(smallDesc);
            }
            tr.appendChild(tdPerfil);

            // Columna Estado
            const tdEstado = document.createElement("td");
            const spanEstado = document.createElement("span");
            if (perfil.activo) {
                spanEstado.className = "estado-activo";
                spanEstado.innerHTML = '<i class="bi bi-check-circle mr-1"></i>Activo';
            } else {
                spanEstado.className = "estado-inactivo";
                spanEstado.innerHTML = '<i class="bi bi-x-circle mr-1"></i>Inactivo';
            }
            tdEstado.appendChild(spanEstado);
            tr.appendChild(tdEstado);

            // Columna Usuarios asignados
            const tdUsuarios = document.createElement("td");
            const spanUsuarios = document.createElement("span");
            spanUsuarios.className = "badge-usuarios-perfil";
            const totalUsu = typeof perfil.usuariosAsignados === "number" ? perfil.usuariosAsignados : 0;
            spanUsuarios.textContent = totalUsu + (totalUsu === 1 ? " usuario" : " usuarios");
            tdUsuarios.appendChild(spanUsuarios);
            tr.appendChild(tdUsuarios);

            // Columna Acciones
            const tdAcciones = document.createElement("td");
            tdAcciones.className = "text-right text-nowrap";

            if (puedeAccesos) {
                const btnAccesos = document.createElement("button");
                btnAccesos.type = "button";
                btnAccesos.className = "btn btn-icono btn-accesos mr-1 btn-accesos-perfil";
                btnAccesos.title = "Gestionar accesos del perfil";
                btnAccesos.innerHTML = '<i class="bi bi-key"></i>';
                btnAccesos.addEventListener("click", () => abrirAccesosParaPerfil(perfil.codigo));
                tdAcciones.appendChild(btnAccesos);
            }

            if (puedeAsignar) {
                const btnAsignar = document.createElement("button");
                btnAsignar.type = "button";
                btnAsignar.className = "btn btn-icono btn-ver-personal mr-1";
                btnAsignar.title = "Gestionar usuarios asignados";
                btnAsignar.innerHTML = '<i class="bi bi-people"></i>';
                btnAsignar.addEventListener("click", () => abrirAsignacionParaPerfil(perfil.codigo));
                tdAcciones.appendChild(btnAsignar);
            }

            const btnEditar = document.createElement("button");
            btnEditar.type = "button";
            btnEditar.className = "btn btn-icono btn-editar mr-1";
            btnEditar.innerHTML = '<i class="bi bi-pencil-square"></i>';
            if (perfil.protegido) {
                btnEditar.disabled = true;
                btnEditar.title = "El perfil ADM está protegido y no se puede editar";
            } else {
                btnEditar.title = "Editar perfil";
                btnEditar.addEventListener("click", () => consultarYEditarPerfil(perfil.codigo));
            }
            tdAcciones.appendChild(btnEditar);

            const btnEliminar = document.createElement("button");
            btnEliminar.type = "button";
            btnEliminar.className = "btn btn-icono btn-eliminar";
            btnEliminar.innerHTML = '<i class="bi bi-trash3"></i>';
            if (perfil.protegido) {
                btnEliminar.disabled = true;
                btnEliminar.title = "El perfil ADM está protegido y no se puede eliminar";
            } else if (!perfil.activo) {
                btnEliminar.disabled = true;
                btnEliminar.title = "El perfil ya se encuentra inactivo";
            } else {
                btnEliminar.title = "Eliminar perfil";
                btnEliminar.addEventListener("click", () => eliminarPerfil(perfil));
            }
            tdAcciones.appendChild(btnEliminar);

            tr.appendChild(tdAcciones);
            cuerpoTablaPerfiles.appendChild(tr);
        });
    }

    async function cargarPerfiles(actualizarGlobales = true) {
        const estadoFiltro = filtroEstadoPerfil ? filtroEstadoPerfil.value : "";
        try {
            if (actualizarGlobales || estadoFiltro === "") {
                const respGlobal = await fetch(API);
                if (respGlobal.status === 401) {
                    redirigirLogin();
                    return;
                }
                if (respGlobal.status === 403) {
                    mostrarError(await leerMensaje(respGlobal, "No tiene permisos para acceder al módulo de perfiles."), "Acceso restringido");
                    return;
                }
                if (!respGlobal.ok) {
                    mostrarError(await leerMensaje(respGlobal, "No se pudo consultar el listado de perfiles."));
                    return;
                }
                const datosGlobales = await respGlobal.json();
                perfilesGlobales = Array.isArray(datosGlobales) ? datosGlobales : [];
                actualizarIndicadores();
                sincronizarSelectorPerfiles();
                window.dispatchEvent(new CustomEvent("sigh:perfiles-actualizados", {
                    detail: {perfiles: perfilesGlobales.slice()}
                }));
            }

            if (!puedeGestionar || !cuerpoTablaPerfiles) {
                return;
            }

            if (estadoFiltro === "") {
                perfilesPorEstado = perfilesGlobales.slice();
            } else {
                const respEstado = await fetch(API + "?activo=" + encodeURIComponent(estadoFiltro));
                if (respEstado.status === 401) {
                    redirigirLogin();
                    return;
                }
                if (!respEstado.ok) {
                    mostrarError(await leerMensaje(respEstado, "No se pudo filtrar el listado de perfiles."));
                    return;
                }
                const datosEstado = await respEstado.json();
                perfilesPorEstado = Array.isArray(datosEstado) ? datosEstado : [];
            }

            renderizarTablaPerfiles();
        } catch (e) {
            mostrarError("No fue posible comunicarse con el servidor para cargar los perfiles.");
        }
    }

    async function consultarYEditarPerfil(codigo) {
        try {
            const respuesta = await fetch(API + "/" + encodeURIComponent(codigo));
            if (respuesta.status === 401) {
                redirigirLogin();
                return;
            }
            if (!respuesta.ok) {
                mostrarError(await leerMensaje(respuesta, "No se pudo consultar el detalle del perfil."));
                return;
            }
            const perfil = await respuesta.json();
            cargarPerfilEnFormulario(perfil);
        } catch (e) {
            mostrarError("Error de conexión al consultar el perfil.");
        }
    }

    function validarFormularioPerfil(payload) {
        if (!payload.nombre) {
            return "El nombre del perfil es obligatorio.";
        }
        if (payload.nombre.length > 100) {
            return "El nombre no puede superar los 100 caracteres.";
        }
        if (payload.descripcion && payload.descripcion.length > 500) {
            return "La descripción no puede superar los 500 caracteres.";
        }
        if (payload.observaciones && payload.observaciones.length > 5000) {
            return "Las observaciones no pueden superar los 5000 caracteres.";
        }
        return null;
    }

    async function guardarPerfil(evento) {
        evento.preventDefault();

        const nombre = normalizarEspacios(nombrePerfil.value);
        const descripcion = (descripcionPerfil.value || "").trim();
        const observaciones = (observacionesPerfil.value || "").trim();
        nombrePerfil.value = nombre;

        const payload = {
            nombre: nombre,
            descripcion: descripcion === "" ? null : descripcion,
            observaciones: observaciones === "" ? null : observaciones
        };

        const error = validarFormularioPerfil(payload);
        if (error) {
            mostrarError(error);
            return;
        }

        const esEdicion = Boolean(codigoEditando);
        const url = esEdicion ? API + "/" + encodeURIComponent(codigoEditando) : API;
        const metodo = esEdicion ? "PUT" : "POST";

        btnGuardarPerfil.disabled = true;
        try {
            const respuesta = await fetch(url, {
                method: metodo,
                headers: {"Content-Type": "application/json"},
                body: JSON.stringify(payload)
            });
            if (respuesta.status === 401) {
                redirigirLogin();
                return;
            }
            if (!respuesta.ok) {
                mostrarError(await leerMensaje(respuesta, "No se pudo guardar el perfil."));
                return;
            }

            const guardado = await respuesta.json();
            const codigoResultado = guardado && guardado.codigo ? guardado.codigo : "";
            const titulo = esEdicion
                ? "Perfil " + codigoResultado + " actualizado"
                : "Perfil " + codigoResultado + " registrado";

            establecerModoRegistro();
            await cargarPerfiles(true);
            Swal.fire({
                icon: "success",
                titleText: titulo,
                confirmButtonColor: "#127c78"
            });
        } catch (e) {
            mostrarError("Error de conexión al guardar el perfil.");
        } finally {
            btnGuardarPerfil.disabled = false;
        }
    }

    function eliminarPerfil(perfil) {
        if (!perfil || perfil.protegido) {
            mostrarError("No se puede eliminar el perfil ADM: es un perfil protegido del sistema.");
            return;
        }
        if (!perfil.activo) {
            return;
        }

        Swal.fire({
            icon: "warning",
            titleText: "Eliminar perfil",
            text: "Se desactivará lógicamente el perfil " + perfil.codigo + " - " + perfil.nombre + ".",
            showCancelButton: true,
            confirmButtonText: "Eliminar",
            cancelButtonText: "Cancelar",
            confirmButtonColor: "#b54747",
            cancelButtonColor: "#627d98"
        }).then(async resultado => {
            if (!resultado.isConfirmed) {
                return;
            }
            try {
                const respuesta = await fetch(API + "/" + encodeURIComponent(perfil.codigo), {
                    method: "DELETE"
                });
                if (respuesta.status === 401) {
                    redirigirLogin();
                    return;
                }
                if (!respuesta.ok) {
                    mostrarError(await leerMensaje(respuesta, "No se pudo eliminar el perfil."));
                    return;
                }

                if (codigoEditando === perfil.codigo) {
                    establecerModoRegistro();
                }
                await cargarPerfiles(true);
                if (puedeAsignar && codigoPerfilAsignacion === perfil.codigo) {
                    await cargarUsuariosDelPerfil(perfil.codigo);
                }
                Swal.fire({
                    icon: "success",
                    titleText: "Perfil eliminado",
                    confirmButtonColor: "#127c78"
                });
            } catch (e) {
                mostrarError("Error de conexión al eliminar el perfil.");
            }
        });
    }

    // ------------------------------------------------------------------
    // Sub-tab 2: Asignación de Usuarios (Dual-List)
    // ------------------------------------------------------------------
    function abrirAsignacionParaPerfil(codigo) {
        if (!puedeAsignar || !selectorPerfilAsignacion) {
            return;
        }
        codigoPerfilAsignacion = codigo;
        selectorPerfilAsignacion.value = codigo;
        activarPestana("#paneAsignacion");
    }

    function abrirAccesosParaPerfil(codigo) {
        if (!puedeAccesos) {
            return;
        }
        activarPestana("#paneAccesos", {codigo: codigo});
    }

    function prepararPestanaAsignacion() {
        if (!puedeAsignar || !selectorPerfilAsignacion) {
            return;
        }
        if (!codigoPerfilAsignacion) {
            const primeroActivo = perfilesGlobales.find(p => p.activo) || perfilesGlobales[0];
            if (primeroActivo) {
                codigoPerfilAsignacion = primeroActivo.codigo;
                selectorPerfilAsignacion.value = primeroActivo.codigo;
            }
        }
        actualizarBannerPerfilSeleccionado();
        if (codigoPerfilAsignacion) {
            cargarUsuariosDelPerfil(codigoPerfilAsignacion);
        } else {
            limpiarDualList("No hay perfiles disponibles para gestionar.");
        }
    }

    function actualizarBannerPerfilSeleccionado() {
        if (!puedeAsignar || !infoPerfilSeleccionado || !alertaPerfilInactivo) {
            return;
        }
        const perfil = buscarPerfilGlobal(codigoPerfilAsignacion);
        if (!perfil) {
            infoPerfilSeleccionado.textContent = "Seleccione un perfil para cargar sus usuarios disponibles y asignados.";
            alertaPerfilInactivo.classList.add("d-none");
            return;
        }
        const estadoTexto = perfil.activo ? "Activo" : "Inactivo";
        const notaProtegido = perfil.protegido
            ? " · Perfil protegido (no permite retirarse a sí mismo ni dejarlo sin usuarios vigentes)"
            : "";
        infoPerfilSeleccionado.textContent =
            "Perfil seleccionado: " + perfil.codigo + " — " + perfil.nombre + " (" + estadoTexto + ")" + notaProtegido;
        alertaPerfilInactivo.classList.toggle("d-none", Boolean(perfil.activo));
    }

    function limpiarDualList(mensaje) {
        if (!puedeAsignar || !lstDisponibles || !lstAsignados) {
            return;
        }
        codigoPerfilMostrado = "";
        disponiblesActuales = [];
        asignadosActuales = [];
        disponiblesVisibles = [];
        asignadosVisibles = [];

        [lstDisponibles, lstAsignados].forEach(select => {
            select.innerHTML = "";
            const opt = document.createElement("option");
            opt.disabled = true;
            opt.textContent = mensaje;
            select.appendChild(opt);
        });
        if (contadorDisponibles) {
            contadorDisponibles.textContent = "0";
        }
        if (contadorAsignados) {
            contadorAsignados.textContent = "0";
        }
        if (badgeAsignadosTab) {
            badgeAsignadosTab.textContent = "0";
        }
        actualizarBotonesDualList();
    }

    function coincideBusquedaUsuario(usuarioDto, termino) {
        if (!termino) {
            return true;
        }
        const codigo = (usuarioDto.codigoUsuario || "").toLowerCase();
        const usuario = (usuarioDto.usuario || "").toLowerCase();
        const nombre = (usuarioDto.nombreCompleto || "").toLowerCase();
        return codigo.includes(termino) || usuario.includes(termino) || nombre.includes(termino);
    }

    function formatearOpcionUsuario(u, marcarSesion) {
        let texto = (u.usuario || "") + " — " + (u.nombreCompleto || "") + " (" + (u.codigoUsuario || "") + ")";
        if (marcarSesion && usuarioSesion && (u.codigoUsuario || "").toUpperCase() === usuarioSesion) {
            texto += " [Sesión actual]";
        }
        return texto;
    }

    function obtenerCodigosSeleccionados(selectEl) {
        return Array.from(selectEl.selectedOptions)
            .filter(opt => !opt.disabled && opt.value)
            .map(opt => opt.value);
    }

    function poblarListaDual(selectEl, lista, textoVacio, marcarSesion) {
        const seleccionPrevia = new Set(obtenerCodigosSeleccionados(selectEl));
        selectEl.innerHTML = "";

        if (lista.length === 0) {
            const opt = document.createElement("option");
            opt.disabled = true;
            opt.textContent = textoVacio;
            selectEl.appendChild(opt);
            return;
        }

        lista.forEach(u => {
            const opt = document.createElement("option");
            opt.value = u.codigoUsuario;
            opt.textContent = formatearOpcionUsuario(u, marcarSesion);
            if (seleccionPrevia.has(u.codigoUsuario)) {
                opt.selected = true;
            }
            selectEl.appendChild(opt);
        });
    }

    function actualizarBotonesDualList() {
        if (!puedeAsignar || !selectorPerfilAsignacion || !lstDisponibles || !lstAsignados) {
            return;
        }
        const perfil = buscarPerfilGlobal(codigoPerfilAsignacion);
        const perfilActivo = Boolean(perfil && perfil.activo);
        const hayPerfil = Boolean(codigoPerfilAsignacion);
        const datosCargados = hayPerfil && codigoPerfilMostrado === codigoPerfilAsignacion;

        const selDisp = obtenerCodigosSeleccionados(lstDisponibles).length;
        const selAsig = obtenerCodigosSeleccionados(lstAsignados).length;

        selectorPerfilAsignacion.disabled = operacionEnCurso;
        if (btnRecargarAsignacion) {
            btnRecargarAsignacion.disabled = operacionEnCurso;
        }

        if (btnAsignarSeleccionados) {
            btnAsignarSeleccionados.disabled = operacionEnCurso || !datosCargados || !perfilActivo || selDisp === 0;
        }
        if (btnAsignarTodos) {
            btnAsignarTodos.disabled = operacionEnCurso || !datosCargados || !perfilActivo || disponiblesVisibles.length === 0;
        }
        if (btnRetirarSeleccionados) {
            btnRetirarSeleccionados.disabled = operacionEnCurso || !datosCargados || selAsig === 0;
        }
        if (btnRetirarTodos) {
            btnRetirarTodos.disabled = operacionEnCurso || !datosCargados || asignadosVisibles.length === 0;
        }
    }

    function renderizarDualList() {
        if (!puedeAsignar || !lstDisponibles || !lstAsignados) {
            return;
        }
        if (!codigoPerfilAsignacion) {
            limpiarDualList("Seleccione un perfil para consultar usuarios.");
            return;
        }
        if (codigoPerfilMostrado !== codigoPerfilAsignacion) {
            actualizarBotonesDualList();
            return;
        }

        const termino = filtroBuscarUsuarios ? filtroBuscarUsuarios.value.trim().toLowerCase() : "";
        disponiblesVisibles = disponiblesActuales.filter(u => coincideBusquedaUsuario(u, termino));
        asignadosVisibles = asignadosActuales.filter(u => coincideBusquedaUsuario(u, termino));

        const vacioDisp = termino
            ? "Sin usuarios disponibles que coincidan con la búsqueda."
            : "No hay usuarios disponibles para asignar.";
        const vacioAsig = termino
            ? "Sin usuarios asignados que coincidan con la búsqueda."
            : "Este perfil no tiene usuarios asignados.";

        poblarListaDual(lstDisponibles, disponiblesVisibles, vacioDisp, false);
        poblarListaDual(lstAsignados, asignadosVisibles, vacioAsig, true);

        if (contadorDisponibles) {
            contadorDisponibles.textContent = termino
                ? disponiblesVisibles.length + " / " + disponiblesActuales.length
                : String(disponiblesActuales.length);
        }
        if (contadorAsignados) {
            contadorAsignados.textContent = termino
                ? asignadosVisibles.length + " / " + asignadosActuales.length
                : String(asignadosActuales.length);
        }
        if (badgeAsignadosTab) {
            badgeAsignadosTab.textContent = String(asignadosActuales.length);
        }

        actualizarBotonesDualList();
    }

    function aplicarAsignacionDto(dto, codigo) {
        solicitudCargaUsuariosSeq++;
        codigoPerfilMostrado = codigo || codigoPerfilAsignacion;
        disponiblesActuales = dto && Array.isArray(dto.disponibles) ? dto.disponibles : [];
        asignadosActuales = dto && Array.isArray(dto.asignados) ? dto.asignados : [];
        renderizarDualList();
    }

    async function cargarUsuariosDelPerfil(codigo) {
        const seq = ++solicitudCargaUsuariosSeq;
        if (!codigo) {
            limpiarDualList("Seleccione un perfil para consultar usuarios.");
            return;
        }
        actualizarBannerPerfilSeleccionado();
        if (codigo !== codigoPerfilMostrado) {
            limpiarDualList("Cargando usuarios del perfil...");
        }
        try {
            const respuesta = await fetch(API + "/" + encodeURIComponent(codigo) + "/usuarios");
            if (respuesta.status === 401) {
                redirigirLogin();
                return;
            }
            if (codigo !== codigoPerfilAsignacion || seq !== solicitudCargaUsuariosSeq) {
                return;
            }
            if (!respuesta.ok) {
                const mensaje = await leerMensaje(respuesta, "No se pudo consultar la asignación de usuarios del perfil.");
                if (codigo !== codigoPerfilAsignacion || seq !== solicitudCargaUsuariosSeq) {
                    return;
                }
                if (codigoPerfilMostrado !== codigo) {
                    limpiarDualList("No se pudieron cargar los usuarios del perfil.");
                }
                mostrarError(mensaje);
                return;
            }
            const dto = await respuesta.json();
            if (codigo !== codigoPerfilAsignacion || seq !== solicitudCargaUsuariosSeq) {
                return;
            }
            aplicarAsignacionDto(dto, codigo);
        } catch (e) {
            if (codigo !== codigoPerfilAsignacion || seq !== solicitudCargaUsuariosSeq) {
                return;
            }
            if (codigoPerfilMostrado !== codigo) {
                limpiarDualList("No se pudieron cargar los usuarios del perfil.");
            }
            mostrarError("Error de conexión al consultar los usuarios del perfil.");
        }
    }

    async function asignarUsuarios(codigos, pedirConfirmacion) {
        const codigoObjetivo = codigoPerfilAsignacion;
        if (operacionEnCurso || !codigoObjetivo || !Array.isArray(codigos) || codigos.length === 0) {
            return;
        }
        const codigosObjetivo = codigos.slice();
        const perfil = buscarPerfilGlobal(codigoObjetivo);
        if (perfil && !perfil.activo) {
            mostrarError("No se pueden asignar usuarios a un perfil inactivo.");
            return;
        }

        const ambitoTexto = (inputAmbitoAsignacion.value || "").trim();
        if (ambitoTexto.length > 255) {
            mostrarError("El ámbito de asignación no puede superar los 255 caracteres.");
            return;
        }

        if (pedirConfirmacion) {
            const nombrePerfilSel = perfil ? perfil.codigo + " - " + perfil.nombre : codigoObjetivo;
            const confirmacion = await Swal.fire({
                icon: "question",
                titleText: "Asignar usuarios",
                text: "Se asignarán " + codigosObjetivo.length + " usuario(s) al perfil " + nombrePerfilSel + ".",
                showCancelButton: true,
                confirmButtonText: "Asignar",
                cancelButtonText: "Cancelar",
                confirmButtonColor: "#127c78",
                cancelButtonColor: "#627d98"
            });
            if (!confirmacion.isConfirmed || operacionEnCurso) {
                return;
            }
        }

        operacionEnCurso = true;
        actualizarBotonesDualList();
        try {
            const respuesta = await fetch(API + "/" + encodeURIComponent(codigoObjetivo) + "/usuarios", {
                method: "POST",
                headers: {"Content-Type": "application/json"},
                body: JSON.stringify({
                    codigosUsuario: codigosObjetivo,
                    ambito: ambitoTexto === "" ? null : ambitoTexto
                })
            });
            if (respuesta.status === 401) {
                redirigirLogin();
                return;
            }
            if (!respuesta.ok) {
                mostrarError(await leerMensaje(respuesta, "No se pudo asignar los usuarios seleccionados."));
                return;
            }

            const dto = await respuesta.json();
            if (codigoObjetivo === codigoPerfilAsignacion) {
                aplicarAsignacionDto(dto, codigoObjetivo);
            }
            await cargarPerfiles(true);
            mostrarExitoToast(codigosObjetivo.length === 1 ? "Usuario asignado al perfil" : codigosObjetivo.length + " usuarios asignados");
        } catch (e) {
            mostrarError("Error de conexión al asignar usuarios.");
        } finally {
            operacionEnCurso = false;
            actualizarBotonesDualList();
        }
    }

    async function retirarUsuarios(codigos) {
        const codigoObjetivo = codigoPerfilAsignacion;
        if (operacionEnCurso || !codigoObjetivo || !Array.isArray(codigos) || codigos.length === 0) {
            return;
        }
        const codigosObjetivo = codigos.slice();
        const perfil = buscarPerfilGlobal(codigoObjetivo);
        const nombrePerfilSel = perfil ? perfil.codigo + " - " + perfil.nombre : codigoObjetivo;

        const confirmacion = await Swal.fire({
            icon: "warning",
            titleText: codigosObjetivo.length === 1 ? "Retirar usuario del perfil" : "Retirar usuarios del perfil",
            text: "Se retirarán " + codigosObjetivo.length + " usuario(s) del perfil " + nombrePerfilSel + " (retiro lógico en SEUXP_USUPER).",
            showCancelButton: true,
            confirmButtonText: "Retirar",
            cancelButtonText: "Cancelar",
            confirmButtonColor: "#b54747",
            cancelButtonColor: "#627d98"
        });
        if (!confirmacion.isConfirmed || operacionEnCurso) {
            return;
        }

        operacionEnCurso = true;
        actualizarBotonesDualList();

        let retirados = 0;
        let ultimoDto = null;
        const errores = [];

        try {
            for (const codigoUsuario of codigosObjetivo) {
                const respuesta = await fetch(
                    API + "/" + encodeURIComponent(codigoObjetivo) + "/usuarios/" + encodeURIComponent(codigoUsuario),
                    {method: "DELETE"}
                );
                if (respuesta.status === 401) {
                    redirigirLogin();
                    return;
                }
                if (!respuesta.ok) {
                    errores.push(await leerMensaje(respuesta, "No se pudo retirar el usuario " + codigoUsuario + "."));
                    continue;
                }
                ultimoDto = await respuesta.json();
                retirados++;
            }

            if (codigoObjetivo === codigoPerfilAsignacion) {
                if (ultimoDto) {
                    aplicarAsignacionDto(ultimoDto, codigoObjetivo);
                } else {
                    await cargarUsuariosDelPerfil(codigoObjetivo);
                }
            }
            await cargarPerfiles(true);

            if (errores.length === 0) {
                mostrarExitoToast(retirados === 1 ? "Usuario retirado del perfil" : retirados + " usuarios retirados");
            } else if (retirados === 0) {
                mostrarError(errores[0]);
            } else {
                Swal.fire({
                    icon: "warning",
                    titleText: "Retiro completado parcialmente",
                    text: "Se retiraron " + retirados + " usuario(s), pero ocurrió una restricción: " + errores[0],
                    confirmButtonColor: "#127c78"
                });
            }
        } catch (e) {
            mostrarError("Error de conexión al retirar usuarios del perfil.");
        } finally {
            operacionEnCurso = false;
            actualizarBotonesDualList();
        }
    }

    // ------------------------------------------------------------------
    // Registro de eventos (con null-checks defensivos por PER / AUP / AOP)
    // ------------------------------------------------------------------
    if (btnNuevoPerfil && puedeGestionar) {
        btnNuevoPerfil.addEventListener("click", () => {
            activarPestana("#paneGestion");
            establecerModoRegistro();
            if (nombrePerfil) {
                nombrePerfil.focus();
            }
        });
    }

    if (btnLimpiarFormPerfil) {
        btnLimpiarFormPerfil.addEventListener("click", () => {
            establecerModoRegistro();
        });
    }

    if (formPerfil) {
        formPerfil.addEventListener("submit", guardarPerfil);
    }

    if (filtroTextoPerfil) {
        filtroTextoPerfil.addEventListener("input", renderizarTablaPerfiles);
    }
    if (filtroEstadoPerfil) {
        filtroEstadoPerfil.addEventListener("change", () => cargarPerfiles(false));
    }
    if (btnLimpiarFiltrosPerfil) {
        btnLimpiarFiltrosPerfil.addEventListener("click", () => {
            if (filtroTextoPerfil) {
                filtroTextoPerfil.value = "";
            }
            if (filtroEstadoPerfil) {
                filtroEstadoPerfil.value = "";
            }
            cargarPerfiles(false);
        });
    }

    if (selectorPerfilAsignacion) {
        selectorPerfilAsignacion.addEventListener("change", () => {
            codigoPerfilAsignacion = selectorPerfilAsignacion.value;
            actualizarBannerPerfilSeleccionado();
            if (codigoPerfilAsignacion) {
                cargarUsuariosDelPerfil(codigoPerfilAsignacion);
            } else {
                solicitudCargaUsuariosSeq++;
                limpiarDualList("Seleccione un perfil para consultar usuarios.");
            }
        });
    }

    if (btnRecargarAsignacion) {
        btnRecargarAsignacion.addEventListener("click", () => {
            if (!operacionEnCurso && codigoPerfilAsignacion) {
                cargarUsuariosDelPerfil(codigoPerfilAsignacion);
            }
        });
    }

    if (filtroBuscarUsuarios) {
        filtroBuscarUsuarios.addEventListener("input", renderizarDualList);
    }
    if (btnLimpiarBusquedaUsuarios) {
        btnLimpiarBusquedaUsuarios.addEventListener("click", () => {
            if (filtroBuscarUsuarios) {
                filtroBuscarUsuarios.value = "";
                renderizarDualList();
                filtroBuscarUsuarios.focus();
            }
        });
    }

    if (lstDisponibles) {
        lstDisponibles.addEventListener("change", actualizarBotonesDualList);
        lstDisponibles.addEventListener("dblclick", () => {
            const seleccionados = obtenerCodigosSeleccionados(lstDisponibles);
            if (seleccionados.length === 1 && btnAsignarSeleccionados && !btnAsignarSeleccionados.disabled) {
                asignarUsuarios(seleccionados, false);
            }
        });
    }

    if (lstAsignados) {
        lstAsignados.addEventListener("change", actualizarBotonesDualList);
        lstAsignados.addEventListener("dblclick", () => {
            const seleccionados = obtenerCodigosSeleccionados(lstAsignados);
            if (seleccionados.length === 1 && btnRetirarSeleccionados && !btnRetirarSeleccionados.disabled) {
                retirarUsuarios(seleccionados);
            }
        });
    }

    if (btnAsignarSeleccionados && lstDisponibles) {
        btnAsignarSeleccionados.addEventListener("click", () => {
            asignarUsuarios(obtenerCodigosSeleccionados(lstDisponibles), false);
        });
    }

    if (btnAsignarTodos) {
        btnAsignarTodos.addEventListener("click", () => {
            asignarUsuarios(disponiblesVisibles.map(u => u.codigoUsuario), true);
        });
    }

    if (btnRetirarSeleccionados && lstAsignados) {
        btnRetirarSeleccionados.addEventListener("click", () => {
            retirarUsuarios(obtenerCodigosSeleccionados(lstAsignados));
        });
    }

    if (btnRetirarTodos) {
        btnRetirarTodos.addEventListener("click", () => {
            retirarUsuarios(asignadosVisibles.map(u => u.codigoUsuario));
        });
    }

    window.addEventListener("sigh:accesos-guardados", () => {
        cargarPerfiles(true);
    });

    function resolverTabInicial() {
        if (tabInicial && document.querySelector(tabInicial)) {
            return tabInicial;
        }
        const primerEnlace = document.querySelector('#tabPerfiles [data-toggle="tab"]');
        return primerEnlace ? primerEnlace.getAttribute("href") : "";
    }

    // Carga inicial vía API respetando tabInicial (PER / AUP / AOP)
    (async () => {
        await cargarPerfiles(true);
        const destinoInicial = resolverTabInicial();
        if (destinoInicial) {
            activarPestana(destinoInicial);
        }
    })();
})();
