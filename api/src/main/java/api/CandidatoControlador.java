package api;

import dto.ResultadoImportacionDTO;
import gestores.GestorCandidatos;
import importacion.LectorCandidatosCSV;
import importacion.ControlImportacion;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/candidatos")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class CandidatoControlador {
    private static final String OPERACION = "cu06_importacion";
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private final GestorCandidatos gestor;
    private final LectorCandidatosCSV lector;

    public CandidatoControlador(GestorCandidatos gestor, LectorCandidatosCSV lector) {
        this.gestor = gestor;
        this.lector = lector;
    }

    @PostMapping("/importar/preparar")
    public Map<String, String> preparar(HttpSession sesion) {
        synchronized (sesion) {
            if (sesion.getAttribute(OPERACION) instanceof ControlImportacion anterior && !anterior.permiteNueva())
                throw new IllegalArgumentException("Ya hay una importación en curso.");
            var control = new ControlImportacion();
            sesion.setAttribute(OPERACION, control);
            return Map.of("operacion", control.getId());
        }
    }

    @PostMapping("/importar/cancelar")
    public Map<String, Boolean> cancelar(@RequestParam("operacion") String operacion, HttpSession sesion) {
        return Map.of("cancelada", control(sesion, operacion).cancelar());
    }

    private ControlImportacion control(HttpSession sesion, String operacion) {
        if (sesion.getAttribute(OPERACION) instanceof ControlImportacion control && control.getId().equals(operacion))
            return control;
        throw new IllegalArgumentException("No existe esa operación de importación en la sesión.");
    }

    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResultadoImportacionDTO importar(@RequestParam("archivo") MultipartFile archivo,
                                            @RequestParam("operacion") String operacion, HttpSession sesion) {
        ControlImportacion control;
        synchronized (sesion) {
            // No se puede reemplazar una operación mientras se está iniciando.
            control = control(sesion, operacion);
            control.iniciar();
        }
        try {
            return procesar(archivo, control);
        } finally {
            control.terminar();
        }
    }

    private ResultadoImportacionDTO procesar(MultipartFile archivo, ControlImportacion control) {
        String nombre = archivo.getOriginalFilename();
        if (archivo.isEmpty() || nombre == null || !nombre.toLowerCase(Locale.ROOT).endsWith(".csv"))
            throw new IllegalArgumentException("Seleccioná un archivo CSV válido.");
        if (archivo.getSize() > MAX_BYTES) throw new IllegalArgumentException("El archivo supera los 5 MB.");
        var decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try (var entrada = new InputStreamReader(archivo.getInputStream(), decoder)) {
            return gestor.importar(lector.leer(entrada), control);
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo leer el archivo. Guardalo como CSV UTF-8.");
        }
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> error(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}
