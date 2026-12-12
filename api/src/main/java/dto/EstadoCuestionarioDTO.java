package dto;

import domain.Enum_estado_cuestionario;

public record EstadoCuestionarioDTO(String estado, String puesto, String empresa,
        String instrucciones, int cantidadAccesos, int maximoAccesos,
        Long segundosRestantes, BloqueCuestionarioDTO bloque, String mensaje,
        String nombre, String apellido, String tipoDocumento, String documento,
        int tiempoMaximoSegundos, java.time.LocalDateTime fechaUltimoIngreso) {
    public static String mensajePara(Enum_estado_cuestionario estado) {
        return switch (estado) {
            case COMPLETO -> "El cuestionario fue completado con éxito.";
            case INCOMPLETO -> "El cuestionario quedó incompleto por tiempo o por superar los accesos permitidos.";
            case SIN_CONTESTAR -> "Venció el plazo para iniciar el cuestionario.";
            default -> "";
        };
    }
}
