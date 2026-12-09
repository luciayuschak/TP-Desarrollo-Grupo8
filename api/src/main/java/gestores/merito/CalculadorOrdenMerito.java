package gestores.merito;

import domain.Enum_estado_cuestionario;
import domain.Evaluacion;
import domain.Resultado_por_competencia;
import dto.DetalleMeritoDTO;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CalculadorOrdenMerito {
    private CalculadorOrdenMerito() {}

    public static List<DetalleMeritoDTO> clasificar(List<Evaluacion> evaluacionesConCandidatos,
            Map<Long, Double> minimos, Map<Long, List<Resultado_por_competencia>> resultados,
            Map<Long, Map<Long, Double>> maximos) {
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

        return List.copyOf(detalles);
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

}
