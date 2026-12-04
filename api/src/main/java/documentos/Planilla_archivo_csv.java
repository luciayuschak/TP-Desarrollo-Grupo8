package documentos;

import dto.PlanillaExportacionCSVDTO;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;


public final class Planilla_archivo_csv implements Documento_generable<byte[]> {
    private final String empresa;
    private final String puesto;
    private final List<PlanillaExportacionCSVDTO> filas;

    public Planilla_archivo_csv(String empresa, String puesto, List<PlanillaExportacionCSVDTO> filas) {
        this.empresa = empresa;
        this.puesto = puesto;
        this.filas = List.copyOf(filas);
    }

    @Override
    public Documento<byte[]> generar() {
        var csv = new StringBuilder("Nro candidato;Apellido;Nombre;Tipo documento;Nro documento;Código Competencia;Resultado;Nombre puesto;Código puesto;Fecha finalización cuestionario\r\n");
        for (var fila : filas) {
            csv.append(Stream.of(fila.nroCandidato(), fila.apellido(), fila.nombre(),
                            fila.tipoDocumento(), fila.documento(), fila.codigoCompetencia(),
                            fila.resultado(), fila.nombrePuesto(), fila.codigoPuesto(), fila.fechaFinalizacion())
                    .map(Planilla_archivo_csv::campo).collect(Collectors.joining(";"))).append("\r\n");
        }
        var ahora = LocalDateTime.now();
        String nombre = ahora.format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm"))
                + "-" + nombreSeguro(empresa) + "-" + nombreSeguro(puesto) + ".csv";
        return new Documento<>(nombre, "text/csv; charset=UTF-8",
                csv.toString().getBytes(StandardCharsets.UTF_8), ahora);
    }

    private static String campo(Object valor) {
        String texto = valor == null ? "" : valor.toString();
        if (texto.contains(";") || texto.contains("\"") || texto.contains("\n") || texto.contains("\r"))
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        return texto;
    }

    private static String nombreSeguro(String valor) {
        return valor.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").strip();
    }
}
