package gestores;

import documentos.Documento;
import documentos.Documento_generable;
import documentos.Planilla_de_calculo;
import dto.ResultadoEvaluacionDTO;
import org.springframework.stereotype.Service;

@Service
public class GestorDocumento {
    public Documento<byte[]> generarPlanilla(ResultadoEvaluacionDTO resultado) {
        return generarDocumento(new Planilla_de_calculo(resultado));
    }

    public <T> Documento<T> generarDocumento(Documento_generable<T> generador) {
        return generador.generar();
    }
}
