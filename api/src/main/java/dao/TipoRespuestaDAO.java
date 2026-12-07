package dao;

import domain.Tipo_respuesta;
import java.util.List;
import java.util.Optional;

public interface TipoRespuestaDAO {
    List<Tipo_respuesta> listar();
    boolean existeNombreTipoRespuesta(String nombre);
    Long guardarTipoRespuesta(Tipo_respuesta tipo);
    Optional<Tipo_respuesta> buscarTipoPorId(Long idTipoRespuesta);
}
