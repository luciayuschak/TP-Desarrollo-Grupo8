package api;

import domain.Enum_estado_cuestionario;
import dto.EntregaBloqueDTO;
import dto.EstadoCuestionarioDTO;
import dto.IngresoCuestionarioDTO;
import gestores.GestorCuestionario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cuestionario")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class CuestionarioControlador {
    private static final String ID = SesionAutenticada.CUESTIONARIO;
    private static final String ACCESO = SesionAutenticada.ACCESO;
    private final GestorCuestionario gestor;

    public CuestionarioControlador(GestorCuestionario gestor) {
        this.gestor = gestor;
    }

    @PostMapping("/autenticar")
    public EstadoCuestionarioDTO autenticar(@RequestBody IngresoCuestionarioDTO datos,
                                           HttpServletRequest request) {

        HttpSession anterior = request.getSession(false);
        if (anterior != null) anterior.invalidate();
        var cuestionario = gestor.autenticar(datos);
        EstadoCuestionarioDTO estado = gestor.representar(cuestionario);
        if (cuestionario.getEstado_cuestionario() == Enum_estado_cuestionario.ACTIVO ||
                cuestionario.getEstado_cuestionario() == Enum_estado_cuestionario.EN_PROCESO) {
            HttpSession sesion = request.getSession(true);
            sesion.setMaxInactiveInterval(30 * 60);
            sesion.setAttribute(ID, cuestionario.getId());
            sesion.setAttribute(ACCESO, cuestionario.getCantidad_accesos());
        }
        return estado;
    }

    @GetMapping("/actual")
    public EstadoCuestionarioDTO actual(HttpServletRequest request) {
        return gestor.ver(id(request), acceso(request));
    }

    @PostMapping("/iniciar")
    public EstadoCuestionarioDTO iniciar(HttpServletRequest request) {
        return gestor.iniciar(id(request), acceso(request));
    }

    @PostMapping("/responder")
    public EstadoCuestionarioDTO responder(@RequestBody EntregaBloqueDTO datos, HttpServletRequest request) {
        return gestor.enviarBloque(id(request), acceso(request), datos);
    }

    @PostMapping("/borrador")
    public EstadoCuestionarioDTO guardarBorrador(@RequestBody EntregaBloqueDTO datos,
                                                  HttpServletRequest request) {
        return gestor.guardarBorrador(id(request), acceso(request), datos);
    }

    @PostMapping("/salir")
    public Map<String, String> salir(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        if (sesion != null) sesion.invalidate();
        return Map.of("mensaje", "Sesión cerrada. Los bloques ya enviados se conservan.");
    }

    private static HttpSession sesion(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        if (sesion == null || !(sesion.getAttribute(ID) instanceof Long)
                || !(sesion.getAttribute(ACCESO) instanceof Integer))
            throw new SecurityException("Debés autenticarte para completar tu cuestionario.");
        return sesion;
    }

    private static long id(HttpServletRequest request) {
        return (Long) sesion(request).getAttribute(ID);
    }

    private static int acceso(HttpServletRequest request) {
        return (Integer) sesion(request).getAttribute(ACCESO);
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Map<String, String>> accesoDenegado(SecurityException e) {
        return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> estadoInvalido(IllegalStateException e) {
        return ResponseEntity.status(409).body(Map.of("error", e.getMessage()));
    }
}
