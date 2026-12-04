package dto;
public record EstadoCuestionarioDTO(String estado, String puesto, String empresa,
        String instrucciones, int cantidadAccesos, int maximoAccesos,
        Long segundosRestantes, BloqueCuestionarioDTO bloque, String mensaje,
        String nombre, String apellido, String tipoDocumento, String documento,
        int tiempoMaximoSegundos, java.time.LocalDateTime fechaUltimoIngreso) {}
