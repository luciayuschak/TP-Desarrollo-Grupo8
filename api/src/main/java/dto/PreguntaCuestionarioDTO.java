package dto;
import java.util.List;
public record PreguntaCuestionarioDTO(Long idPreguntaCuestionario, String nombre,
                                     String texto, List<OpcionCuestionarioDTO> opciones,
                                     Long respuestaGuardada) {}
