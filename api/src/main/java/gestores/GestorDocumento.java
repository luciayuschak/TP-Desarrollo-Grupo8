package gestores;

import documentos.DatosPlanilla;
import documentos.Documento;
import documentos.Documento_generable;
import documentos.EstrategiaPlanilla;
import dto.OrdenMeritoDTO;
import dto.ResultadoEvaluacionDTO;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class GestorDocumento {
    private final Map<String, EstrategiaPlanilla> estrategiasPlanilla;
    private final Documento_generable<OrdenMeritoDTO, OrdenMeritoDTO> ordenMeritoJson;

    public GestorDocumento(List<EstrategiaPlanilla> estrategias,
                           @Qualifier("ordenMeritoJson") Documento_generable<OrdenMeritoDTO, OrdenMeritoDTO> ordenMeritoJson) {
        this.estrategiasPlanilla = estrategias.stream().collect(Collectors.toUnmodifiableMap(
                estrategia -> normalizarFormato(estrategia.formato()), Function.identity()));
        if (!estrategiasPlanilla.containsKey("xls"))
            throw new IllegalStateException("La estrategia XLS obligatoria no está disponible.");
        this.ordenMeritoJson = ordenMeritoJson;
    }

    public Documento<byte[]> generarPlanilla(ResultadoEvaluacionDTO resultado, String formato) {
        var estrategia = estrategiasPlanilla.get(normalizarFormato(formato));
        if (estrategia == null)
            throw new IllegalArgumentException("Formato de planilla no admitido.");
        return estrategia.generar(DatosPlanilla.paraClaves(resultado));
    }

    public Documento<OrdenMeritoDTO> generarOrdenMerito(OrdenMeritoDTO datos) {
        return ordenMeritoJson.generar(datos);
    }

    private static String normalizarFormato(String formato) {
        return formato == null || formato.isBlank() ? "xls" : formato.strip().toLowerCase(Locale.ROOT);
    }
}
