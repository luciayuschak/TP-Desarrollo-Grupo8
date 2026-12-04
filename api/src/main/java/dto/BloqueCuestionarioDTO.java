package dto;
import java.util.List;
public record BloqueCuestionarioDTO(int numero, int total,
                                   List<PreguntaCuestionarioDTO> preguntas) {}
