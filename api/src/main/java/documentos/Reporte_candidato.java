package documentos;

import dto.ReporteCandidatoDTO;
import java.time.LocalDateTime;
import java.util.Objects;

public final class Reporte_candidato implements Documento_generable<ReporteCandidatoDTO, ReporteCandidatoDTO> {
    @Override
    public Documento<ReporteCandidatoDTO> generar(ReporteCandidatoDTO datos) {
        return new Documento<>("reporte-candidato", "application/json", Objects.requireNonNull(datos), LocalDateTime.now());
    }
}
