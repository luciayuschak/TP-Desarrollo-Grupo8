package documentos;

import dto.*;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DocumentoTest {
    @Test
    void ordenMeritoConservaDatosYOrden() {
        var puesto = new PuestoListadoDTO(100, "Java", "Empresa", 0, 0);
        var eval = new EvaluacionMeritoDTO(1L, "Evaluación");
        var detalle = new DetalleMeritoDTO(1L, "Evaluación", 2, "DNI", "30123456", "Pérez", "Ana",
                "COMPLETO", "ORDEN_MERITO", 9.0, 10.0, null, null, null, 1);
        var fecha = LocalDate.of(2026, 11, 26);
        var esperado = new OrdenMeritoDTO(puesto, List.of(eval), List.of(detalle), fecha, "Consultor");
        Documento_generable<OrdenMeritoDTO> generador = new Orden_de_merito(puesto, List.of(eval), List.of(detalle), fecha, "Consultor");
        assertEquals(esperado, generador.generar().contenido());
    }

    @Test
    void planillaExcelMantieneFormatoYClaves() throws Exception {
        var candidato = new CandidatoEvaluacionDTO(2, "Núñez", "Ana", "DNI", "30123456", "PRUEBA12");
        var datos = new ResultadoEvaluacionDTO(1L, "Evaluación", "Programación", "Empresa", List.of(candidato), BigDecimal.TEN);
        var archivo = new Planilla_de_calculo(datos).generar();
        assertEquals("application/vnd.ms-excel", archivo.tipoContenido());
        assertTrue(archivo.nombre().endsWith("-Programacion.xls"));
        try (var libro = new HSSFWorkbook(new ByteArrayInputStream(archivo.contenido()))) {
            var hoja = libro.getSheet("Candidatos");
            assertEquals("Clave de ingreso", hoja.getRow(0).getCell(5).getStringCellValue());
            assertEquals("Núñez", hoja.getRow(1).getCell(0).getStringCellValue());
            assertEquals("30123456", hoja.getRow(1).getCell(3).getStringCellValue());
            assertEquals("PRUEBA12", hoja.getRow(1).getCell(5).getStringCellValue());
        }
    }

    @Test
    void planillaRechazaDatosAusentesYClavesInvalidas() {
        assertThrows(IllegalArgumentException.class, () -> new Planilla_de_calculo(null).generar());
        var candidato = new CandidatoEvaluacionDTO(2, "Pérez", "Ana", "DNI", "30123456", "corta");
        var datos = new ResultadoEvaluacionDTO(1L, "Evaluación", "Java", "Empresa", List.of(candidato), BigDecimal.TEN);
        assertThrows(IllegalArgumentException.class, () -> new Planilla_de_calculo(datos).generar());
    }

    @Test
    void csvRespetaColumnasYEscapaSeparadores() {
        var fila = new PlanillaExportacionCSVDTO(2, "Núñez;Pérez", "Ana \"A\"", "DNI", "30123456",
                1L, 8.5, "Java", 100, LocalDateTime.of(2026, 11, 26, 10, 30));
        var archivo = new Planilla_archivo_csv("Empresa", "Java", List.of(fila)).generar();
        var texto = new String(archivo.contenido(), StandardCharsets.UTF_8);
        assertTrue(archivo.nombre().endsWith("-Empresa-Java.csv"));
        assertEquals(10, texto.split("\r\n")[0].split(";").length);
        assertTrue(texto.contains("2;\"Núñez;Pérez\";\"Ana \"\"A\"\"\";DNI;30123456;1;8.5;Java;100;2026-11-26T10:30"));
    }

    @Test
    void reporteComparativoConservaDatosDePresentacion() {
        var puesto = new PuestoListadoDTO(100, "Java", "Empresa", 0, 0);
        var fila = new ReporteCandidatoDTO.DetalleCompetenciaDTO(1L, "Java", 7, 8, 1, "APROBADO");
        var datos = new ReporteCandidatoDTO(puesto, 2, "Pérez", "Ana", "DNI", "30123456", "APROBADO",
                LocalDate.of(2026, 11, 26), List.of(fila));
        assertEquals(datos, new Reporte_candidato(datos).generar().contenido());
    }
}
