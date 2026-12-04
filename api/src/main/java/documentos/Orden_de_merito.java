package documentos;

import dto.DetalleMeritoDTO;
import dto.EvaluacionMeritoDTO;
import dto.OrdenMeritoDTO;
import dto.PuestoListadoDTO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


public final class Orden_de_merito implements Documento_generable<OrdenMeritoDTO> {
    private final PuestoListadoDTO puesto;
    private final List<EvaluacionMeritoDTO> evaluaciones;
    private final List<DetalleMeritoDTO> candidatos;
    private final LocalDate fechaEmision;
    private final String emitidoPor;

    public Orden_de_merito(PuestoListadoDTO puesto, List<EvaluacionMeritoDTO> evaluaciones,
                           List<DetalleMeritoDTO> candidatos, LocalDate fechaEmision, String emitidoPor) {
        this.puesto = puesto;
        this.evaluaciones = List.copyOf(evaluaciones);
        this.candidatos = List.copyOf(candidatos);
        this.fechaEmision = fechaEmision;
        this.emitidoPor = emitidoPor;
    }

    @Override
    public Documento<OrdenMeritoDTO> generar() {
        var datos = new OrdenMeritoDTO(puesto, evaluaciones, candidatos, fechaEmision, emitidoPor);

        return new Documento<>("orden-de-merito", "application/json", datos, LocalDateTime.now());
    }
}
