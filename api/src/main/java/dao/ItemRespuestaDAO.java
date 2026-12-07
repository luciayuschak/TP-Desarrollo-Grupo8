package dao;

import domain.Item_respuesta;
import java.util.List;

public interface ItemRespuestaDAO {
    List<Item_respuesta> buscarPorTipo(Long idTipoRespuesta);
    void guardarItemRespuesta(Long idTipoRespuesta, Item_respuesta item);
}
