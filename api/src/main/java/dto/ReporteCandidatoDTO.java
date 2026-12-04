package dto;

import java.time.LocalDate;
import java.util.List;


public record ReporteCandidatoDTO(PuestoListadoDTO puesto, Integer nroCandidato,
                                  String apellido, String nombre, String tipoDocumento,
                                  String documento, String resultado, LocalDate fechaEmision,
                                  List<DetalleCompetenciaDTO> competencias) {
    public ReporteCandidatoDTO {
        competencias = List.copyOf(competencias);
    }

    public record DetalleCompetenciaDTO(Long idCompetencia, String competencia,
                                        double requerido, double obtenido,
                                        double diferencia, String estado) {}
}
