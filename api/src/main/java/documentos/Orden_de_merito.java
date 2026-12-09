package documentos;

import dto.OrdenMeritoDTO;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

@Component("ordenMeritoJson")
public final class Orden_de_merito implements Documento_generable<OrdenMeritoDTO, OrdenMeritoDTO> {
    @Override
    public Documento<OrdenMeritoDTO> generar(OrdenMeritoDTO datos) {
        var contenido = new OrdenMeritoDTO(datos.puesto(), List.copyOf(datos.evaluaciones()),
                List.copyOf(datos.candidatos()), datos.fechaEmision(), datos.emitidoPor());
        return new Documento<>("orden-de-merito", "application/json", contenido, LocalDateTime.now());
    }
}
