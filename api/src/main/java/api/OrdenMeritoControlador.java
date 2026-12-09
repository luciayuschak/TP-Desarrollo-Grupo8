package api;

import dto.BusquedaPuestoDTO;
import dto.EvaluacionMeritoDTO;
import dto.OrdenMeritoDTO;
import dto.PuestoListadoDTO;
import dto.PuestoOpcionDTO;
import dto.SolicitudMeritoDTO;
import gestores.GestorOrdenMerito;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orden-merito")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class OrdenMeritoControlador {
    private final GestorOrdenMerito gestor;
    public OrdenMeritoControlador(GestorOrdenMerito gestor) { this.gestor = gestor; }

    @GetMapping("/opciones/puestos")
    public List<PuestoOpcionDTO> opcionesPuestos() { return gestor.listarOpcionesPuestos(); }

    @GetMapping("/puestos")
    public List<PuestoListadoDTO> buscarPuestos(
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String empresa) {
        return gestor.buscarPuestos(new BusquedaPuestoDTO(codigo, nombre, empresa));
    }

    @GetMapping("/puestos/{codigoPuesto}/evaluaciones")
    public List<EvaluacionMeritoDTO> evaluaciones(@PathVariable Integer codigoPuesto) {
        return gestor.buscarEvaluaciones(codigoPuesto);
    }

    @PostMapping("/emitir")
    public OrdenMeritoDTO emitirOrdenMerito(@RequestBody SolicitudMeritoDTO solicitud) {
        return gestor.emitirOrdenMerito(solicitud);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarSolicitudInvalida(IllegalArgumentException error) {
        return ResponseEntity.badRequest().body(Map.of("error", error.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> manejarEstadoInvalido(IllegalStateException error) {
        return ResponseEntity.status(409).body(Map.of("error", error.getMessage()));
    }
}
