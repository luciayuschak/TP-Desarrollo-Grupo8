package documentos;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component("planillaCsv")
public final class Planilla_archivo_csv implements EstrategiaPlanilla {
    @Override
    public String formato() { return "csv"; }

    @Override
    public Documento<byte[]> generar(DatosPlanilla datos) {
        var csv = new StringBuilder();
        agregarFila(csv, datos.encabezados());
        for (var fila : datos.filas()) agregarFila(csv, fila);
        var ahora = LocalDateTime.now();
        String nombre = ahora.format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm")) + "-" + datos.nombreBase() + ".csv";
        return new Documento<>(nombre, "text/csv; charset=UTF-8",
                csv.toString().getBytes(StandardCharsets.UTF_8), ahora);
    }

    private static void agregarFila(StringBuilder csv, List<String> fila) {
        csv.append(fila.stream().map(Planilla_archivo_csv::campo).collect(Collectors.joining(";"))).append("\r\n");
    }

    private static String campo(String texto) {
        String contenido = texto.stripLeading();
        if ((!contenido.isEmpty() && "=+-@".indexOf(contenido.charAt(0)) >= 0)
                || texto.startsWith("\t") || texto.startsWith("\r") || texto.startsWith("\n"))
            texto = "'" + texto;
        if (texto.contains(";") || texto.contains("\"") || texto.contains("\n") || texto.contains("\r"))
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        return texto;
    }
}
