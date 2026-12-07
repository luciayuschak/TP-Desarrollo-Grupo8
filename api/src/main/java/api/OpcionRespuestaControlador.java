package api;

import dto.AltaOpcionRespuestaDTO;
import dto.OpcionRespuestaDTO;
import dto.OpcionRespuestaListadoDTO;
import gestores.GestorOpcionesRespuesta;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/opciones-respuesta")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class OpcionRespuestaControlador {
    private final GestorOpcionesRespuesta gestor;

    public OpcionRespuestaControlador(GestorOpcionesRespuesta gestor) { this.gestor = gestor; }

    @GetMapping
    public List<OpcionRespuestaListadoDTO> listar(@RequestParam(name = "nombre", required = false) String nombre) {
        return gestor.buscar(nombre);
    }

    @PostMapping
    public ResponseEntity<OpcionRespuestaDTO> alta(@RequestBody AltaOpcionRespuestaDTO datos) {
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
        return ResponseEntity.status(409).body(Map.of("error", "No se pudo registrar la opción. Verificá el nombre, los órdenes y las descripciones de las alternativas."));
    }
}
