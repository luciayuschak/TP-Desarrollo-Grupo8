package gestores;

import documentos.Orden_de_merito;
import gestores.merito.CalculadorOrdenMerito;
import dao.CandidatoDAO;
import dao.CaracteristicaPuestoDAO;
import dao.EvaluacionDAO;
import dao.PuestoDAO;
import dao.PreguntaPorCuestionarioDAO;
import dao.ResultadoCompetenciaDAO;
import domain.Caracteristica_puesto;
import domain.Cuestionario;
import domain.Evaluacion;
import domain.Enum_estado_cuestionario;
import domain.Resultado_por_competencia;
import dto.BusquedaPuestoDTO;
import dto.EvaluacionMeritoDTO;
import dto.OrdenMeritoDTO;
import dto.PuestoListadoDTO;
import dto.PuestoOpcionDTO;
import dto.SolicitudMeritoDTO;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorOrdenMerito {
    private final GestorDocumento documentos;
    private final PuestoDAO puestoDAO;
    private final EvaluacionDAO evaluacionDAO;
    private final CandidatoDAO candidatoDAO;
    private final CaracteristicaPuestoDAO caracteristicaDAO;
    private final ResultadoCompetenciaDAO resultadoDAO;
    private final PreguntaPorCuestionarioDAO preguntaCuestionarioDAO;

    public GestorOrdenMerito(PuestoDAO puestoDAO, EvaluacionDAO evaluacionDAO, CandidatoDAO candidatoDAO, CaracteristicaPuestoDAO caracteristicaDAO, ResultadoCompetenciaDAO resultadoDAO, PreguntaPorCuestionarioDAO preguntaCuestionarioDAO, GestorDocumento documentos) {
        this.documentos = documentos;
        this.puestoDAO = puestoDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.candidatoDAO = candidatoDAO;
        this.caracteristicaDAO = caracteristicaDAO;
        this.resultadoDAO = resultadoDAO;
        this.preguntaCuestionarioDAO = preguntaCuestionarioDAO;
    }

    @Transactional(readOnly = true)
    public List<PuestoOpcionDTO> listarOpcionesPuestos() {
        return puestoDAO.listarOpciones().stream()
                .map(p -> new PuestoOpcionDTO(p.getCodigo(), p.getNombre(), p.getEmpresa().getNombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PuestoListadoDTO> buscarPuestos(BusquedaPuestoDTO filtros) {
        if (filtros == null) throw new IllegalArgumentException("Ingrese al menos un filtro.");
        String textoCodigo = limpiar(filtros.codigo());
        String nombre = limpiar(filtros.nombre());
        String empresa = limpiar(filtros.empresa());
        if (textoCodigo == null && nombre == null && empresa == null) {
            throw new IllegalArgumentException("Ingrese al menos un criterio de búsqueda.");
        }
        Integer codigo = null;
        if (textoCodigo != null) {
            try {
                codigo = Integer.valueOf(textoCodigo);
                if (codigo <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("El código del puesto debe ser un entero positivo.");
            }
        }
        var puestos = puestoDAO.buscar(codigo, nombre, empresa);
        var codigos = puestos.stream().map(p -> p.getCodigo()).toList();
        Map<Integer, Integer> candidatos = candidatoDAO.contarCandidatos(codigos);
        Map<Integer, Integer> completas = evaluacionDAO.contarEvaluacionesCompletas(codigos);
        return puestos.stream().map(p -> new PuestoListadoDTO(p.getCodigo(), p.getNombre(),
                p.getEmpresa().getNombre(), candidatos.getOrDefault(p.getCodigo(), 0),
                completas.getOrDefault(p.getCodigo(), 0))).toList();
    }

    @Transactional(readOnly = true)
    public List<EvaluacionMeritoDTO> buscarEvaluaciones(Integer codigoPuesto) {
        validarCodigo(codigoPuesto);
        return evaluacionDAO.buscarPorPuesto(codigoPuesto).stream()
                .map(e -> new EvaluacionMeritoDTO(e.getId_evaluacion(), e.getNombre(),
                        e.getDescripcion(), e.getFecha_inicio(), null)).toList();
    }

    @Transactional(readOnly = true)
    public OrdenMeritoDTO emitirOrdenMerito(SolicitudMeritoDTO solicitud) {
        if (solicitud == null) throw new IllegalArgumentException("La solicitud es obligatoria.");
        validarCodigo(solicitud.codigoPuesto());
        var puestos = puestoDAO.buscar(solicitud.codigoPuesto(), null, null);
        if (puestos.isEmpty()) throw new IllegalArgumentException("El puesto seleccionado no existe.");
        var evaluaciones = evaluacionDAO.buscarPorPuesto(solicitud.codigoPuesto());
        if (evaluaciones.isEmpty()) throw new IllegalStateException("El puesto no posee evaluaciones.");

        Set<Long> idsPermitidos = new HashSet<>();
        for (var eval : evaluaciones) idsPermitidos.add(eval.getId_evaluacion());
        Set<Long> seleccion = new LinkedHashSet<>();
        if (solicitud.todas()) {
            seleccion.addAll(idsPermitidos);
        } else {
            if (solicitud.idsEvaluacion() == null || solicitud.idsEvaluacion().isEmpty()) {
                throw new IllegalArgumentException("Seleccione una o varias evaluaciones, o TODAS.");
            }
            for (var id : solicitud.idsEvaluacion()) {
                if (id == null || !idsPermitidos.contains(id)) {
                    throw new IllegalArgumentException("La evaluación seleccionada no pertenece al puesto.");
                }
                seleccion.add(id);
            }
        }

        var evaluacionesConCandidatos = evaluacionDAO.buscarEvaluacionesConCandidatos(
                solicitud.codigoPuesto(), List.copyOf(seleccion));
        var completos = evaluacionesConCandidatos.stream()
                .flatMap(e -> e.getCandidatos().stream())
                .flatMap(c -> c.getCuestionarios().stream())
                .filter(q -> q.getEstado_cuestionario() == Enum_estado_cuestionario.COMPLETO)
                .map(Cuestionario::getId).distinct().toList();


        Map<Long, Double> minimos = new HashMap<>();
        if (!completos.isEmpty()) {
            for (Caracteristica_puesto requisito : caracteristicaDAO.buscarCaracteristicas(solicitud.codigoPuesto())) {
                minimos.put(requisito.getCompetencia().getId_competencia(),
                        requisito.getPonderacion_competencia());
            }
            if (minimos.isEmpty()) {
                throw new IllegalStateException("El puesto no tiene competencias requeridas para evaluar los cuestionarios completos.");
            }
        }
        Map<Long, List<Resultado_por_competencia>> resultados = resultadoDAO.buscarResultados(
                solicitud.codigoPuesto(), completos);

        var maximos = preguntaCuestionarioDAO.buscarMaximosPorCompetencia(completos);
        var detalles = CalculadorOrdenMerito.clasificar(evaluacionesConCandidatos, minimos, resultados, maximos);

        var evaluacionesSeleccionadas = evaluaciones.stream()
                .filter(e -> seleccion.contains(e.getId_evaluacion()))
                .map(e -> {
                    var completa = evaluacionesConCandidatos.stream()
                            .filter(ec -> ec.getId_evaluacion().equals(e.getId_evaluacion())).findFirst();
                    return new EvaluacionMeritoDTO(e.getId_evaluacion(), e.getNombre(), e.getDescripcion(),
                            e.getFecha_inicio(), completa.map(Evaluacion::getFecha_fin).orElse(null));
                }).toList();
        var puesto = puestos.getFirst();
        var generador = new Orden_de_merito(
                new PuestoListadoDTO(puesto.getCodigo(), puesto.getNombre(),
                        puesto.getEmpresa().getNombre(), 0, 0),
                evaluacionesSeleccionadas, detalles,
                LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")),
                limpiar(solicitud.emitidoPor()) == null ? "No informado" : limpiar(solicitud.emitidoPor()));
        return documentos.generarDocumento(generador).contenido();
    }

    private static void validarCodigo(Integer codigo) {
        if (codigo == null || codigo <= 0) {
            throw new IllegalArgumentException("Seleccione un puesto válido.");
        }
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
