package documentos;

import dto.ReporteCandidatoDTO;
import java.time.LocalDateTime;
import java.util.Objects;


public final class Reporte_candidato implements Documento_generable<ReporteCandidatoDTO> {
    private final ReporteCandidatoDTO datos;

    public Reporte_candidato(ReporteCandidatoDTO datos) {
        this.datos = Objects.requireNonNull(datos);
    }

    @Override
    public Documento<ReporteCandidatoDTO> generar() {
        return new Documento<>("reporte-candidato", "application/json", datos, LocalDateTime.now());
    }
}
