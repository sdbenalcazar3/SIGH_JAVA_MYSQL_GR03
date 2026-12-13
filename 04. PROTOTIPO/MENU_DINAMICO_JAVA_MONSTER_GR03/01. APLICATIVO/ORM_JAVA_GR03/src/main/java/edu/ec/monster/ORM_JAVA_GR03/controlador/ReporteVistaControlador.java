package edu.ec.monster.ORM_JAVA_GR03.controlador;

import edu.ec.monster.ORM_JAVA_GR03.modelo.Cargo;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Departamento;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.CargoServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.DepartamentoServicio;
import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controlador MVC para la vista protegida /WEB-INF/jsp/reportes.jsp.
 * Carga los catalogos SSR de departamentos y cargos usados por los filtros de los reportes.
 */
@Controller
public class ReporteVistaControlador {

    private final LoginServicio loginServicio;
    private final DepartamentoServicio departamentoServicio;
    private final CargoServicio cargoServicio;

    public ReporteVistaControlador(LoginServicio loginServicio, DepartamentoServicio departamentoServicio,
            CargoServicio cargoServicio) {
        this.loginServicio = loginServicio;
        this.departamentoServicio = departamentoServicio;
        this.cargoServicio = cargoServicio;
    }

    @GetMapping("/reportes")
    public String mostrarReportes(@RequestParam(required = false) String tipo, HttpSession session,
            Model model) {
        String codigoUsuario = session == null
                ? null
                : (String) session.getAttribute(SesionInterceptor.ATRIBUTO_USUARIO);
        Usuario usuario = codigoUsuario == null
                ? null
                : loginServicio.buscarPorCodigo(codigoUsuario).orElse(null);
        if (usuario == null) {
            if (session != null) {
                session.invalidate();
            }
            return "redirect:/login?expirada";
        }

        boolean departamentos = puede(codigoUsuario, LoginServicio.OPCION_REPORTE_DEPARTAMENTOS);
        boolean cargos = puede(codigoUsuario, LoginServicio.OPCION_REPORTE_CARGOS);
        boolean personal = puede(codigoUsuario, LoginServicio.OPCION_REPORTE_PERSONAL);
        List<String> permitidos = new ArrayList<>();
        if (departamentos) {
            permitidos.add("departamentos");
        }
        if (cargos) {
            permitidos.add("cargos");
        }
        if (personal) {
            permitidos.add("personal");
        }
        if (permitidos.isEmpty()) {
            return "redirect:/inicio?sinPermiso";
        }

        List<Departamento> listaDepartamentos = departamentoServicio.listar().stream()
                .sorted(Comparator.comparing(Departamento::getCodigoDepartamento,
                        Comparator.nullsLast(String::compareTo)))
                .toList();
        List<Cargo> listaCargos = cargoServicio.listar().stream()
                .sorted(Comparator.comparing(Cargo::getCodigoCargo,
                        Comparator.nullsLast(String::compareTo)))
                .toList();

        model.addAttribute("usuario", usuario);
        model.addAttribute("persona", usuario.getPersona());
        model.addAttribute("listaDepartamentos", listaDepartamentos);
        model.addAttribute("listaCargos", listaCargos);
        model.addAttribute("puedeReporteDepartamentos", departamentos);
        model.addAttribute("puedeReporteCargos", cargos);
        model.addAttribute("puedeReportePersonal", personal);
        model.addAttribute("tipoInicial", tipo != null && permitidos.contains(tipo) ? tipo : permitidos.get(0));
        return "reportes";
    }

    private boolean puede(String codigoUsuario, String opcion) {
        return loginServicio.tieneAlgunaOpcion(codigoUsuario, opcion, LoginServicio.OPCION_REPORTES);
    }
}
