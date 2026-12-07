package api;

import dto.AltaFactorDTO;
import dto.FactorDTO;
import dto.OpcionSimpleDTO;
import dto.OrdenesFactorDTO;
import gestores.GestorFactor;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/factores")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class FactorControlador {
    private final GestorFactor gestor;

    public FactorControlador(GestorFactor gestor) { this.gestor = gestor; }

    @GetMapping
    public List<FactorDTO> listar(@RequestParam(name = "competencia", required = false) String competencia,
                                  @RequestParam(name = "nombre", required = false) String nombre) {
        return gestor.buscar(competencia, nombre);
    }

    @GetMapping("/competencias")
    public List<OpcionSimpleDTO> competencias() { return gestor.listarCompetencias(); }

    @GetMapping("/ordenes")
    public OrdenesFactorDTO ordenes(@RequestParam(name = "idCompetencia") Long idCompetencia) {
        return gestor.listarOrdenes(idCompetencia);
    }

    @PostMapping
    public ResponseEntity<FactorDTO> alta(@RequestBody AltaFactorDTO datos) {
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
        return ResponseEntity.status(409).body(Map.of("error", "No se pudo registrar el factor. Verificá el código, el nombre, la competencia y el número de orden."));
    }
}
