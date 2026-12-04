package dao;

import domain.Pregunta;
import java.util.List;

public interface PreguntaDAO {
    List<Pregunta> buscar(String competencia, String factor, String nombrePregunta);
    boolean existeNombreEnFactor(Long idFactor, String nombrePregunta);
    boolean existeTextoEnFactor(Long idFactor, String textoPregunta);
    List<Pregunta> buscarPreguntasActivasDelPuesto(Integer codigoPuesto);
    Pregunta guardar(Pregunta pregunta);
}
