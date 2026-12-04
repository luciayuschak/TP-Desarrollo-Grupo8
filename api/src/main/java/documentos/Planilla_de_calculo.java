package documentos;

import dto.ResultadoEvaluacionDTO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.text.Normalizer;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;


public final class Planilla_de_calculo implements Documento_generable<byte[]> {
    private final ResultadoEvaluacionDTO resultado;

    public Planilla_de_calculo(ResultadoEvaluacionDTO resultado) {
        this.resultado = resultado;
    }

    @Override
    public Documento<byte[]> generar() {
        if (resultado == null || resultado.idEvaluacion() == null || resultado.candidatos() == null
                || resultado.candidatos().isEmpty() || resultado.puesto() == null)
            throw new IllegalArgumentException("No existen datos de evaluación para exportar.");
        if (resultado.candidatos().size() > 65_535)
            throw new IllegalArgumentException("El formato XLS admite hasta 65.535 candidatos por hoja.");
        try (var libro = new HSSFWorkbook(); var bytes = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet("Candidatos");
            String[] titulos = {"Apellido", "Nombre", "Tipo documento", "Nro documento", "Nro candidato", "Clave de ingreso"};
            var encabezado = hoja.createRow(0);
            for (int columna = 0; columna < titulos.length; columna++)
                encabezado.createCell(columna).setCellValue(titulos[columna]);
            int fila = 1;
            for (var candidato : resultado.candidatos()) {
                if (candidato.claveIngreso() == null || !candidato.claveIngreso().matches("[A-Z0-9]{8}"))
                    throw new IllegalArgumentException("Las claves de la planilla no son válidas.");
                var celdas = hoja.createRow(fila++);
                String[] datos = {candidato.apellido(), candidato.nombre(), candidato.tipoDocumento(),
                        candidato.documento(), String.valueOf(candidato.nroCandidato()), candidato.claveIngreso()};
                for (int columna = 0; columna < datos.length; columna++)
                    celdas.createCell(columna).setCellValue(datos[columna] == null ? "" : datos[columna]);
            }
            int[] anchos = {6500, 6000, 5200, 5400, 4700, 5400};
            for (int i = 0; i < anchos.length; i++) hoja.setColumnWidth(i, anchos[i]);
            libro.write(bytes);
            String nombrePuesto = Normalizer.normalize(resultado.puesto(), Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "")
                    .replaceAll("[\\/:*?\"<>|\\p{Cntrl}]", "_")
                    .strip();
            if (nombrePuesto.length() > 70) nombrePuesto = nombrePuesto.substring(0, 70);
            String nombreArchivo = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm")) + "-" + nombrePuesto + ".xls";
            return new Documento<>(nombreArchivo, "application/vnd.ms-excel", bytes.toByteArray(), LocalDateTime.now());
        } catch (IOException e) {
            throw new UncheckedIOException("No fue posible generar la planilla Excel.", e);
        }
    }
}
