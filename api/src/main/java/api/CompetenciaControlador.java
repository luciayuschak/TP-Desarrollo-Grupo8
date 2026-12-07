package api;

import dto.AltaCompetenciaDTO;
import dto.CompetenciaDTO;
import gestores.GestorCompetencia;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/competencias")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class CompetenciaControlador {
    private final GestorCompetencia gestor;

    public CompetenciaControlador(GestorCompetencia gestor) { this.gestor = gestor; }

    @GetMapping
    public List<CompetenciaDTO> listar(@RequestParam(name = "nombre", required = false) String nombre) { return gestor.buscar(nombre); }

    @PostMapping
    public ResponseEntity<CompetenciaDTO> alta(@RequestBody AltaCompetenciaDTO datos) {
        return ResponseEntity.status(201).body(gestor.darDeAlta(datos));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> conflicto(IllegalStateException e) {
        return ResponseEntity.status(409).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integridad(DataIntegrityViolationException e) {
        return ResponseEntity.status(409).body(Map.of("error", "No se pudo registrar la competencia. Verificá que el código y el nombre no estén repetidos."));
    }
}
