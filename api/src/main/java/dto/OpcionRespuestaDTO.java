package dto;

import java.util.List;

public record OpcionRespuestaDTO(Long id, String nombre, String descripcion, List<ItemRespuestaDTO> opciones) {}
