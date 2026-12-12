package documentos;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.springframework.stereotype.Component;

@Component("planillaExcel")
public final class Planilla_de_calculo implements EstrategiaPlanilla {
    @Override
    public String formato() { return "xls"; }

    @Override
    public Documento<byte[]> generar(DatosPlanilla datos) {
        if (datos.filas().size() > 65_535)
            throw new IllegalArgumentException("El formato XLS admite hasta 65.535 candidatos por hoja.");
        if (datos.encabezados().size() > 256)
            throw new IllegalArgumentException("El formato XLS admite hasta 256 columnas.");
        try (var libro = new HSSFWorkbook(); var bytes = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet(datos.hoja());
            var encabezado = hoja.createRow(0);
            for (int columna = 0; columna < datos.encabezados().size(); columna++)
                encabezado.createCell(columna).setCellValue(datos.encabezados().get(columna));
            int numeroFila = 1;
            for (var fila : datos.filas()) {
                var celdas = hoja.createRow(numeroFila++);
                for (int columna = 0; columna < fila.size(); columna++)
                    celdas.createCell(columna).setCellValue(fila.get(columna));
            }
            for (int i = 0; i < datos.anchos().size(); i++) hoja.setColumnWidth(i, datos.anchos().get(i));
            libro.write(bytes);
            var ahora = LocalDateTime.now();
            String nombre = ahora.format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm")) + "-" + datos.nombreBase() + ".xls";
            return new Documento<>(nombre, "application/vnd.ms-excel", bytes.toByteArray(), ahora);
        } catch (IOException e) {
            throw new UncheckedIOException("No fue posible generar la planilla Excel.", e);
        }
    }
}
