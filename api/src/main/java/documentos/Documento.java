package documentos;

import java.time.LocalDateTime;


public record Documento<T>(String nombre, String tipoContenido, T contenido,
                           LocalDateTime fechaGeneracion) {}
