package dao;

import domain.Pregunta;

public interface PonderacionRespuestaDAO {
    void guardar(Pregunta pregunta);
    void eliminarPorPregunta(Long idPregunta);
}
