package edu.ec.monster.ORM_JAVA_GR03.controlador;

import edu.ec.monster.ORM_JAVA_GR03.modelo.Opcion;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Persona;
import edu.ec.monster.ORM_JAVA_GR03.modelo.Usuario;
import edu.ec.monster.ORM_JAVA_GR03.repository.OpcionRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.SistemaRepository;
import edu.ec.monster.ORM_JAVA_GR03.repository.UsuarioRepository;
import edu.ec.monster.ORM_JAVA_GR03.seguridad.SesionInterceptor;
import edu.ec.monster.ORM_JAVA_GR03.servicio.LoginServicio;
import jakarta.servlet.http.HttpSession;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Vista informativa protegida {@code /modulo/{codigo}} para las opciones sin CRUD propio.
 * SIS, USU y OPC muestran ademas su catalogo en solo lectura (nunca hashes de clave).
 */
@Controller
public class ModuloVistaControlador {

    private final LoginServicio loginServicio;
    private final SistemaRepository sistemaRepository;
    private final UsuarioRepository usuarioRepository;
    private final OpcionRepository opcionRepository;

    public ModuloVistaControlador(LoginServicio loginServicio, SistemaRepository sistemaRepository,
            UsuarioRepository usuarioRepository, OpcionRepository opcionRepository) {
        this.loginServicio = loginServicio;
        this.sistemaRepository = sistemaRepository;
        this.usuarioRepository = usuarioRepository;
        this.opcionRepository = opcionRepository;
    }

    private record Catalogo(List<String> columnas, List<Map<String, String>> registros) {}

    @GetMapping("/modulo/{codigo}")
    public String mostrarModulo(@PathVariable String codigo, HttpSession session, Model model) {
        String codigoUsuario = session == null
                ? null
                : (String) session.getAttribute(SesionInterceptor.ATRIBUTO_USUARIO);
        Usuario usuario = loginServicio.buscarPorCodigo(codigoUsuario).orElse(null);
        if (usuario == null) {
            if (session != null) {
                session.invalidate();
            }
            return "redirect:/login?expirada";
        }
        Opcion opcion = loginServicio.opcionesPermitidas(codigoUsuario).stream()
                .filter(item -> item.getCodigoOpcion().equalsIgnoreCase(codigo))
                .filter(item -> Boolean.TRUE.equals(item.getActivo()))
                .findFirst()
                .orElse(null);
        if (opcion == null) {
            return "redirect:/inicio?sinPermiso";
        }

        Catalogo catalogo = catalogo(opcion.getCodigoOpcion());
        model.addAttribute("usuario", usuario);
        model.addAttribute("persona", usuario.getPersona());
        model.addAttribute("opcion", opcion);
        model.addAttribute("columnasCatalogo", catalogo.columnas());
        model.addAttribute("registrosCatalogo", catalogo.registros());
        return "modulo-info";
    }

    private Catalogo catalogo(String codigo) {
        return switch (codigo) {
            case "SIS" -> tabla(List.of("Código", "Nombre", "Activo"),
                    sistemaRepository.findAll().stream()
                            .sorted(Comparator.comparing(s -> s.getCodigoSistema()))
                            .map(s -> List.of(texto(s.getCodigoSistema()), texto(s.getNombre()),
                                    siNo(s.getActivo())))
                            .toList());
            case "USU" -> tabla(List.of("Código", "Usuario", "Persona", "Estado"),
                    usuarioRepository.findAll().stream()
                            .sorted(Comparator.comparing(Usuario::getCodigoUsuario))
                            .map(u -> List.of(texto(u.getCodigoUsuario()), texto(u.getUsuario()),
                                    nombreCompleto(u.getPersona()),
                                    u.getEstado() == null ? "" : texto(u.getEstado().getCodigoEstado())))
                            .toList());
            case "OPC" -> tabla(List.of("Código", "Nombre", "Módulo", "Operación", "Activo"),
                    opcionRepository.findAll().stream()
                            .sorted(Comparator.comparing(Opcion::getCodigoOpcion))
                            .map(o -> List.of(texto(o.getCodigoOpcion()), texto(o.getNombre()),
                                    texto(o.getModulo()), texto(o.getOperacion()), siNo(o.getActivo())))
                            .toList());
            default -> new Catalogo(List.of(), List.of());
        };
    }

    private Catalogo tabla(List<String> columnas, List<List<String>> filas) {
        List<Map<String, String>> registros = filas.stream().map(fila -> {
            Map<String, String> registro = new LinkedHashMap<>();
            for (int i = 0; i < columnas.size(); i++) {
                registro.put(columnas.get(i), fila.get(i));
            }
            return registro;
        }).toList();
        return new Catalogo(columnas, registros);
    }

    private static String nombreCompleto(Persona persona) {
        return persona == null ? "" : (texto(persona.getNombres()) + " " + texto(persona.getApellidos())).trim();
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private static String siNo(Boolean valor) {
        return Boolean.TRUE.equals(valor) ? "Sí" : "No";
    }
}
