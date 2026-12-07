package gestores;

import documentos.Documento;
import documentos.Documento_generable;
import documentos.Orden_de_merito;
import documentos.Planilla_de_calculo;
import dto.ResultadoEvaluacionDTO;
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
import dto.DetalleMeritoDTO;
import dto.EvaluacionMeritoDTO;
import dto.OrdenMeritoDTO;
import dto.PuestoListadoDTO;
import dto.PuestoOpcionDTO;
import dto.SolicitudMeritoDTO;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorDocumento {
    private final PuestoDAO puestoDAO;
    private final EvaluacionDAO evaluacionDAO;
    private final CandidatoDAO candidatoDAO;
    private final CaracteristicaPuestoDAO caracteristicaDAO;
    private final ResultadoCompetenciaDAO resultadoDAO;
    private final PreguntaPorCuestionarioDAO preguntaCuestionarioDAO;

    public GestorDocumento(PuestoDAO puestoDAO, EvaluacionDAO evaluacionDAO, CandidatoDAO candidatoDAO, CaracteristicaPuestoDAO caracteristicaDAO, ResultadoCompetenciaDAO resultadoDAO, PreguntaPorCuestionarioDAO preguntaCuestionarioDAO) {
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
        var detalles = new ArrayList<DetalleMeritoDTO>();
        for (var evaluacion : evaluacionesConCandidatos) {
            for (var candidato : evaluacion.getCandidatos()) {

                var cuestionario = candidato.getCuestionarios().isEmpty()
                        ? null : candidato.getCuestionarios().getFirst();
                var usuario = candidato.getUsuario();
                String estado = cuestionario == null ? "SIN_CUESTIONARIO" :
                        cuestionario.getEstado_cuestionario().name();
                String grupo = estado;
                Double puntaje = null;
                Double puntajeMaximo = null;
                if (cuestionario != null && cuestionario.getEstado_cuestionario() == Enum_estado_cuestionario.COMPLETO) {
                    Map<Long, Double> obtenidos = new HashMap<>();
                    for (var r : resultados.getOrDefault(cuestionario.getId(), List.of())) {
                        obtenidos.put(r.getCompetencia().getId_competencia(), r.getPuntaje_obtenido());
                    }
                    if (minimos.keySet().stream().anyMatch(id -> !obtenidos.containsKey(id)
                            || obtenidos.get(id) == null)) {
                        throw new IllegalStateException("Faltan resultados por competencia para el cuestionario "
                                + cuestionario.getId() + ". No se puede emitir un orden de mérito confiable.");
                    }
                    puntaje = minimos.keySet().stream().mapToDouble(obtenidos::get).sum();
                    var maximosCuestionario = maximos.getOrDefault(cuestionario.getId(), Map.of());
                    if (maximosCuestionario.keySet().containsAll(minimos.keySet()))
                        puntajeMaximo = minimos.keySet().stream().mapToDouble(maximosCuestionario::get).sum();
                    boolean alcanza = minimos.entrySet().stream()
                            .allMatch(e -> obtenidos.get(e.getKey()) >= e.getValue());
                    grupo = alcanza ? "ORDEN_MERITO" : "NO_ALCANZA_MINIMOS";
                }
                detalles.add(new DetalleMeritoDTO(
                        evaluacion.getId_evaluacion(), evaluacion.getNombre(),
                        candidato.getNro_candidato(), usuario.getTipo_documento().name(),
                        usuario.getDocumento(), usuario.getApellido(), usuario.getNombre(),
                        estado, grupo, puntaje, puntajeMaximo,
                        cuestionario == null ? null : cuestionario.getFecha_inicio(),
                        cuestionario == null ? null : cuestionario.getFecha_fin(),
                        cuestionario == null ? null : cuestionario.getFecha_ultimo_ingreso(),
                        cuestionario == null ? null : cuestionario.getCantidad_accesos()));
            }
        }

        detalles.sort(Comparator.comparing(DetalleMeritoDTO::idEvaluacion)
                .thenComparingInt(d -> ordenGrupo(d.grupo()))
                .thenComparing(DetalleMeritoDTO::puntajeObtenido,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(DetalleMeritoDTO::apellido, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(DetalleMeritoDTO::nombre, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(DetalleMeritoDTO::nroCandidato));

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
                evaluacionesSeleccionadas, List.copyOf(detalles),
                LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")),
                limpiar(solicitud.emitidoPor()) == null ? "No informado" : limpiar(solicitud.emitidoPor()));
        return generarDocumento(generador).contenido();
    }

    public Documento<byte[]> generarPlanilla(ResultadoEvaluacionDTO resultado) {
        return generarDocumento(new Planilla_de_calculo(resultado));
    }

    public <T> Documento<T> generarDocumento(Documento_generable<T> generador) {
        return generador.generar();
    }

    private static int ordenGrupo(String grupo) {
        return switch (grupo) {
            case "ORDEN_MERITO" -> 0;
            case "EN_PROCESO" -> 1;
            case "INCOMPLETO" -> 2;
            case "ACTIVO" -> 3;
            case "SIN_CONTESTAR" -> 4;
            case "SIN_CUESTIONARIO" -> 5;
            case "NO_ALCANZA_MINIMOS" -> 6;
            default -> 7;
        };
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
