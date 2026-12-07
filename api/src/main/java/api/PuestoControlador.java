package api;

import dto.AltaPuestoDTO;
import dto.OpcionesPuestoDTO;
import dto.PuestoDTO;
import dto.PuestoOpcionDTO;
import gestores.GestorPuesto;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/puestos")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class PuestoControlador {
    private final GestorPuesto gestor;

    public PuestoControlador(GestorPuesto gestor) { this.gestor = gestor; }

    @GetMapping
    public List<PuestoOpcionDTO> listar(@RequestParam(name = "codigo", required = false) String codigo,
                                        @RequestParam(name = "nombre", required = false) String nombre,
                                        @RequestParam(name = "empresa", required = false) String empresa) {
        if (codigo == null && nombre == null && empresa == null) return gestor.listarPuestos();
        return gestor.buscarPuestos(codigo, nombre, empresa);
    }

    @GetMapping("/opciones")
    public OpcionesPuestoDTO opciones() { return gestor.listarOpciones(); }

    @PostMapping
    public ResponseEntity<PuestoDTO> alta(@RequestBody AltaPuestoDTO datos) {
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
        return ResponseEntity.status(409).body(Map.of("error", "No se pudo registrar el puesto. Verificá que el código y el nombre no estén repetidos y que la empresa y las competencias existan."));
    }
}
