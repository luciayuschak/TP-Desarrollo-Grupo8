package dao;

import domain.Pregunta;
import java.util.List;

public interface PreguntaDAO {
    List<Pregunta> buscar(String competencia, String factor, String nombrePregunta);
    boolean existeNombreEnFactor(Long idFactor, String nombrePregunta);
    boolean existeTextoEnFactor(Long idFactor, String textoPregunta);
    List<Pregunta> buscarPreguntasEvaluables(Integer codigoPuesto);
    Pregunta guardar(Pregunta pregunta);
    java.util.Optional<Pregunta> buscarPreguntaActivaPorId(Long id);
    boolean existeNombreEnFactorExcepto(Long idFactor, String nombrePregunta, Long idPregunta);
    boolean existeTextoEnFactorExcepto(Long idFactor, String textoPregunta, Long idPregunta);
    void actualizar(Pregunta pregunta);
    void eliminarLogicamente(Long idPregunta);
}
