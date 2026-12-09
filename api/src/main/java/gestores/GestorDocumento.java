package gestores;

import documentos.DatosPlanilla;
import documentos.Documento;
import documentos.Documento_generable;
import dto.OrdenMeritoDTO;
import dto.ResultadoEvaluacionDTO;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class GestorDocumento {
    private final Documento_generable<DatosPlanilla, byte[]> planillaExcel;
    private final Documento_generable<OrdenMeritoDTO, OrdenMeritoDTO> ordenMeritoJson;

    public GestorDocumento(@Qualifier("planillaExcel") Documento_generable<DatosPlanilla, byte[]> planillaExcel,
                           @Qualifier("ordenMeritoJson") Documento_generable<OrdenMeritoDTO, OrdenMeritoDTO> ordenMeritoJson) {
        this.planillaExcel = planillaExcel;
        this.ordenMeritoJson = ordenMeritoJson;
    }

    public Documento<byte[]> generarPlanilla(ResultadoEvaluacionDTO resultado) {
        return generarDocumento(DatosPlanilla.paraClaves(resultado), planillaExcel);
    }

    public Documento<OrdenMeritoDTO> generarOrdenMerito(OrdenMeritoDTO datos) {
        return generarDocumento(datos, ordenMeritoJson);
    }

    public <D, T> Documento<T> generarDocumento(D datos, Documento_generable<D, T> estrategia) {
        return estrategia.generar(datos);
    }
}
