package documentos;

import dto.PlanillaExportacionCSVDTO;
import dto.ResultadoEvaluacionDTO;
import java.text.Normalizer;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public record DatosPlanilla(String nombreBase, String hoja, List<String> encabezados,
                           List<List<String>> filas, List<Integer> anchos) {
    public DatosPlanilla {
        encabezados = List.copyOf(encabezados);
        filas = filas.stream().map(List::copyOf).toList();
        anchos = List.copyOf(anchos);
        int columnas = encabezados.size();
        if (columnas == 0 || filas.stream().anyMatch(fila -> fila.size() != columnas)
                || (!anchos.isEmpty() && anchos.size() != columnas))
            throw new IllegalArgumentException("Las filas y los encabezados de la planilla no coinciden.");
    }

    public static DatosPlanilla paraClaves(ResultadoEvaluacionDTO resultado) {
        if (resultado == null || resultado.idEvaluacion() == null || resultado.candidatos() == null
                || resultado.candidatos().isEmpty() || resultado.puesto() == null)
            throw new IllegalArgumentException("No existen datos de evaluación para exportar.");
        var filas = resultado.candidatos().stream().map(candidato -> {
            if (candidato.claveIngreso() == null || !candidato.claveIngreso().matches("[A-Z0-9]{8}"))
                throw new IllegalArgumentException("Las claves de la planilla no son válidas.");
            return fila(candidato.apellido(), candidato.nombre(), candidato.tipoDocumento(),
                    candidato.documento(), String.valueOf(candidato.nroCandidato()), candidato.claveIngreso());
        }).toList();
        String nombrePuesto = nombreSeguro(Normalizer.normalize(resultado.puesto(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", ""));
        if (nombrePuesto.length() > 70) nombrePuesto = nombrePuesto.substring(0, 70);
        return new DatosPlanilla(nombrePuesto, "Candidatos",
                List.of("Apellido", "Nombre", "Tipo documento", "Nro documento", "Nro candidato", "Clave de ingreso"),
                filas, List.of(6500, 6000, 5200, 5400, 4700, 5400));
    }

    public static DatosPlanilla paraResultados(String empresa, String puesto, List<PlanillaExportacionCSVDTO> resultados) {
        var filas = resultados.stream().map(r -> fila(r.nroCandidato(), r.apellido(), r.nombre(),
                r.tipoDocumento(), r.documento(), r.codigoCompetencia(), r.resultado(), r.nombrePuesto(),
                r.codigoPuesto(), r.fechaFinalizacion())).toList();
        return new DatosPlanilla(nombreSeguro(empresa) + "-" + nombreSeguro(puesto), "Resultados",
                List.of("Nro candidato", "Apellido", "Nombre", "Tipo documento", "Nro documento", "Código Competencia",
                        "Resultado", "Nombre puesto", "Código puesto", "Fecha finalización cuestionario"),
                filas, List.of());
    }

    private static List<String> fila(Object... valores) {
        return Stream.of(valores).map(valor -> Objects.toString(valor, "")).toList();
    }

    private static String nombreSeguro(String valor) {
        return valor.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").strip();
    }
}
