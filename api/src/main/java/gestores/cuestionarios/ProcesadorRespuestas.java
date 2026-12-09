package gestores.cuestionarios;

import domain.Bloque_cuestionario;
import domain.Ponderacion_respuesta;
import domain.Pregunta_por_cuestionario;
import dto.EntregaBloqueDTO;
import dto.RespuestaCuestionarioDTO;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ProcesadorRespuestas {
    private ProcesadorRespuestas() {}

    public static void completar(Bloque_cuestionario actual, EntregaBloqueDTO entrega) {
        if (actual.isCompleto()) throw new IllegalStateException("El bloque no está listo para completarse.");
        if (entrega == null || entrega.numeroBloque() != actual.getNumero_de_bloque()
                || entrega.respuestas() == null)
            throw new IllegalArgumentException("El bloque solicitado no corresponde al bloque pendiente.");
        if (entrega.respuestas().size() != actual.getPreguntas().size())
            throw new IllegalArgumentException("Debés responder todas las preguntas del bloque.");

        Map<Long, Long> respuestas = new HashMap<>();
        for (RespuestaCuestionarioDTO respuesta : entrega.respuestas()) {
            if (respuesta == null || respuesta.idPreguntaCuestionario() == null || respuesta.idItem() == null
                    || respuestas.putIfAbsent(respuesta.idPreguntaCuestionario(), respuesta.idItem()) != null)
                throw new IllegalArgumentException("Las respuestas deben ser únicas y completas.");
        }


        Map<Long, Ponderacion_respuesta> opcionesValidadas = new HashMap<>();
        for (Pregunta_por_cuestionario pregunta : actual.getPreguntas()) {
            Long idRespuesta = respuestas.get(pregunta.getId_pregunta_cuestionario());
            if (idRespuesta == null)
                throw new IllegalArgumentException("Falta responder la pregunta: "
                        + pregunta.getPregunta().getPregunta());
            var ponderacion = pregunta.getPregunta().getPonderacionRespuestas().stream()
                    .filter(p -> p.getItem_respuesta().getId_item_respuesta().equals(idRespuesta))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Respuesta inválida para una pregunta del bloque."));
            opcionesValidadas.put(pregunta.getId_pregunta_cuestionario(), ponderacion);
        }
        for (Pregunta_por_cuestionario pregunta : actual.getPreguntas()) {
            var opcion = opcionesValidadas.get(pregunta.getId_pregunta_cuestionario());
            pregunta.responder(opcion.getItem_respuesta(), opcion.getPonderacion());
        }
        actual.marcarCompleto();
    }

    public static void guardarBorrador(Bloque_cuestionario pendiente, EntregaBloqueDTO entrega) {
        if (pendiente.isCompleto()) throw new IllegalStateException("No se permite editar un bloque completo.");
        if (entrega == null || entrega.numeroBloque() != pendiente.getNumero_de_bloque()
                || entrega.respuestas() == null)
            throw new IllegalArgumentException("El borrador no corresponde al bloque actual.");
        Map<Long, Long> respuestas = new HashMap<>();
        Set<Long> preguntasPermitidas = new HashSet<>();
        for (var pregunta : pendiente.getPreguntas())
            preguntasPermitidas.add(pregunta.getId_pregunta_cuestionario());
        for (var r : entrega.respuestas()) {
            if (r == null || r.idPreguntaCuestionario() == null || r.idItem() == null
                    || !preguntasPermitidas.contains(r.idPreguntaCuestionario())
                    || respuestas.putIfAbsent(r.idPreguntaCuestionario(), r.idItem()) != null)
                throw new IllegalArgumentException("El borrador contiene respuestas inválidas.");
        }
        Map<Long, Ponderacion_respuesta> opcionesValidadas = new HashMap<>();
        for (var pregunta : pendiente.getPreguntas()) {
            Long idItem = respuestas.get(pregunta.getId_pregunta_cuestionario());
            if (idItem == null) continue;
            var opcion = pregunta.getPregunta().getPonderacionRespuestas().stream()
                    .filter(o -> o.getItem_respuesta().getId_item_respuesta().equals(idItem))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Una respuesta del borrador no existe."));
            opcionesValidadas.put(pregunta.getId_pregunta_cuestionario(), opcion);
        }
        for (var pregunta : pendiente.getPreguntas()) {
            var opcion = opcionesValidadas.get(pregunta.getId_pregunta_cuestionario());
            pregunta.guardarBorrador(opcion == null ? null : opcion.getItem_respuesta(),
                    opcion == null ? null : opcion.getPonderacion());
        }
    }
}
