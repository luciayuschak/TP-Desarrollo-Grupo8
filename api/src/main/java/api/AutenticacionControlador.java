package api;

import dto.IngresoConsultorDTO;
import dto.SesionDTO;
import gestores.GestorAutenticacion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/autenticacion")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class AutenticacionControlador {
    private final GestorAutenticacion gestor;

    public AutenticacionControlador(GestorAutenticacion gestor) {
        this.gestor = gestor;
    }

    @PostMapping("/consultor")
    public SesionDTO autenticar(@RequestBody IngresoConsultorDTO datos, HttpServletRequest request) {
        SesionAutenticada.cerrar(request);
        String usuario = gestor.autenticarConsultor(datos);
        HttpSession sesion = request.getSession(true);
        sesion.setMaxInactiveInterval(30 * 60);
        sesion.setAttribute(SesionAutenticada.CONSULTOR, usuario);
        return new SesionDTO("CONSULTOR", usuario);
    }

    @GetMapping("/sesion")
    public ResponseEntity<SesionDTO> sesion(HttpServletRequest request) {
        String consultor = SesionAutenticada.consultor(request);
        if (consultor != null) return ResponseEntity.ok(new SesionDTO("CONSULTOR", consultor));
        if (SesionAutenticada.esCandidato(request)) return ResponseEntity.ok(new SesionDTO("CANDIDATO", null));
        return ResponseEntity.status(401).build();
    }

    @PostMapping("/salir")
    public ResponseEntity<Void> salir(HttpServletRequest request) {
        SesionAutenticada.cerrar(request);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Map<String, String>> credencialesInvalidas(SecurityException e) {
        return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> directorioNoDisponible(IllegalStateException e) {
        return ResponseEntity.status(503).body(Map.of("error", e.getMessage()));
    }
}
