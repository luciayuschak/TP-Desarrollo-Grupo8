package api;

import dto.CandidatoEvaluacionDTO;
import dto.PreparacionEvaluacionDTO;
import dto.PuestoEvaluacionDTO;
import dto.PuestoOpcionDTO;
import dto.ResultadoEvaluacionDTO;
import dto.SolicitudEvaluacionDTO;
import gestores.GestorEvaluacion;
import gestores.GestorDocumento;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
@RequestMapping("/api/evaluar-candidatos")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true", exposedHeaders = "Content-Disposition")
public class EvaluacionControlador {
    private final GestorEvaluacion gestor;
    private final GestorDocumento gestorDocumento;

    public EvaluacionControlador(GestorEvaluacion gestor, GestorDocumento gestorDocumento) {
        this.gestor = gestor;
        this.gestorDocumento = gestorDocumento;
    }

    @GetMapping("/candidatos")
    public List<CandidatoEvaluacionDTO> buscarCandidatos(
            @RequestParam(required = false) String apellido,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Integer nroCandidato) {
        return gestor.buscarCandidatos(apellido, nombre, nroCandidato);
    }

    @PostMapping("/verificar-candidatos")
    public Map<String, String> verificarCandidatos(@RequestBody SolicitudEvaluacionDTO solicitud) {
        if (solicitud == null || solicitud.candidatos() == null)
            throw new IllegalArgumentException("Seleccioná al menos un candidato.");
        gestor.verificarCandidatos(solicitud.candidatos().stream()
                .map(c -> c == null ? null : c.nroCandidato()).toList());
        return Map.of("mensaje", "Los candidatos pueden continuar a la elección del puesto.");
    }

    @GetMapping("/puestos")
    public List<PuestoOpcionDTO> listarPuestos() { return gestor.listarPuestos(); }

    @GetMapping("/puestos/{codigo}")
    public PuestoEvaluacionDTO detallePuesto(@PathVariable Integer codigo) {
        return gestor.obtenerPuesto(codigo);
    }

    @PostMapping("/preparar")
    public PreparacionEvaluacionDTO preparar(@RequestBody SolicitudEvaluacionDTO solicitud) {
        return gestor.preparar(solicitud);
    }

    @PostMapping("/finalizar")
    public ResultadoEvaluacionDTO finalizar(@RequestBody SolicitudEvaluacionDTO solicitud) {
        return gestor.finalizar(solicitud);
    }




    @PostMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@RequestBody ResultadoEvaluacionDTO resultado,
            @RequestParam(defaultValue = "xls") String formato) {
        var documento = gestorDocumento.generarPlanilla(resultado, formato);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + documento.nombre() + "\"")
                .contentType(MediaType.parseMediaType(documento.tipoContenido()))
                .body(documento.contenido());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarDatos(IllegalArgumentException error) {
        return ResponseEntity.badRequest().body(Map.of("error", error.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> manejarEstado(IllegalStateException error) {
        return ResponseEntity.status(409).body(Map.of("error", error.getMessage()));
    }
}
