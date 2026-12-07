package api;

import dto.BusquedaPreguntaDTO;
import dto.ModificarPreguntaDTO;
import dto.PreguntaDetalleDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import dto.PreguntaListadoDTO;
import dto.AltaPreguntaDTO;
import dto.OpcionSimpleDTO;
import dto.ItemRespuestaDTO;
import dto.PreguntaCreadaDTO;
import gestores.GestorPreguntas;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/preguntas")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class PreguntaControlador {
    private final GestorPreguntas gestorPreguntas;

    public PreguntaControlador(GestorPreguntas gestorPreguntas) {
        this.gestorPreguntas = gestorPreguntas;
    }

    @GetMapping("/opciones/competencias")
    public List<String> opcionesCompetencias() { return gestorPreguntas.listarCompetencias(); }

    @GetMapping("/opciones/factores")
    public List<String> opcionesFactores(@RequestParam(required = false) String competencia) {
        return gestorPreguntas.listarFactores(competencia);
    }

    @GetMapping
    public List<PreguntaListadoDTO> buscar(
            @RequestParam(required = false) String competencia,
            @RequestParam(required = false) String factor,
            @RequestParam(required = false) String nombrePregunta) {
        return gestorPreguntas.buscar(new BusquedaPreguntaDTO(competencia, factor, nombrePregunta));
    }

    @GetMapping("/alta/competencias")
    public List<OpcionSimpleDTO> competenciasAlta() {
        return gestorPreguntas.competenciasAlta();
    }

    @GetMapping("/alta/factores")
    public List<OpcionSimpleDTO> factoresAlta(@RequestParam Long idCompetencia) {
        return gestorPreguntas.factoresAlta(idCompetencia);
    }

    @GetMapping("/alta/tipos-respuesta")
    public List<OpcionSimpleDTO> tiposRespuestaAlta() {
        return gestorPreguntas.tiposRespuestaAlta();
    }

    @GetMapping("/alta/tipos-respuesta/{idTipoRespuesta}/items")
    public List<ItemRespuestaDTO> itemsAlta(
            @org.springframework.web.bind.annotation.PathVariable Long idTipoRespuesta) {
        return gestorPreguntas.itemsRespuestaAlta(idTipoRespuesta);
    }

    @PostMapping("/alta")
    public ResponseEntity<PreguntaCreadaDTO> darDeAlta(@RequestBody AltaPreguntaDTO datos) {
        return ResponseEntity.status(org.springframework.http.HttpStatus.CREATED)
                .body(gestorPreguntas.darDeAlta(datos));
    }

    @GetMapping("/{id}")
    public PreguntaDetalleDTO obtener(@PathVariable Long id) {
        return gestorPreguntas.obtener(id);
    }

    @PutMapping("/{id}")
    public PreguntaDetalleDTO modificar(@PathVariable Long id, @RequestBody ModificarPreguntaDTO datos) {
        return gestorPreguntas.modificar(id, datos);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> eliminar(@PathVariable Long id, HttpServletRequest request) {
        return Map.of("mensaje", gestorPreguntas.eliminar(id, SesionAutenticada.consultor(request)));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarFiltroInvalido(IllegalArgumentException error) {
        return ResponseEntity.badRequest().body(Map.of("error", error.getMessage()));
    }
}
