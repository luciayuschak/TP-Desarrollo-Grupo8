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
        Documento_generable<OrdenMeritoDTO, OrdenMeritoDTO> generador = new Orden_de_merito();
        assertEquals(esperado, generador.generar(esperado).contenido());
    }

    @Test
    void planillaExcelMantieneFormatoYClaves() throws Exception {
        var candidato = new CandidatoEvaluacionDTO(2, "Núñez", "Ana", "DNI", "30123456", "PRUEBA12");
        var datos = new ResultadoEvaluacionDTO(1L, "Evaluación", "Programación", "Empresa", List.of(candidato), BigDecimal.TEN);
        var archivo = new Planilla_de_calculo().generar(DatosPlanilla.paraClaves(datos));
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
        assertThrows(IllegalArgumentException.class, () -> DatosPlanilla.paraClaves(null));
        var candidato = new CandidatoEvaluacionDTO(2, "Pérez", "Ana", "DNI", "30123456", "corta");
        var datos = new ResultadoEvaluacionDTO(1L, "Evaluación", "Java", "Empresa", List.of(candidato), BigDecimal.TEN);
        assertThrows(IllegalArgumentException.class, () -> new Planilla_de_calculo().generar(DatosPlanilla.paraClaves(datos)));
    }

    @Test
    void csvRespetaColumnasYEscapaSeparadores() {
        var fila = new PlanillaExportacionCSVDTO(2, "Núñez;Pérez", "Ana \"A\"", "DNI", "30123456",
                1L, 8.5, "Java", 100, LocalDateTime.of(2026, 11, 26, 10, 30));
        var archivo = new Planilla_archivo_csv().generar(DatosPlanilla.paraResultados("Empresa", "Java", List.of(fila)));
        var texto = new String(archivo.contenido(), StandardCharsets.UTF_8);
        assertTrue(archivo.nombre().endsWith("-Empresa-Java.csv"));
        assertEquals(10, texto.split("\r\n")[0].split(";").length);
        assertTrue(texto.contains("2;\"Núñez;Pérez\";\"Ana \"\"A\"\"\";DNI;30123456;1;8.5;Java;100;2026-11-26T10:30"));
    }

    @Test
    void mismasFilasConEstrategiasIntercambiables() throws Exception {
        var candidato = new CandidatoEvaluacionDTO(2, "Núñez", "Ana", "DNI", "30123456", "PRUEBA12");
        var resultado = new ResultadoEvaluacionDTO(1L, "Evaluación", "Java", "Empresa", List.of(candidato), BigDecimal.TEN);
        var datos = DatosPlanilla.paraClaves(resultado);
        var contexto = new gestores.GestorDocumento(new Planilla_de_calculo(), new Orden_de_merito());
        var excel = contexto.generarDocumento(datos, new Planilla_de_calculo());
        var csv = contexto.generarDocumento(datos, new Planilla_archivo_csv());
        assertEquals("application/vnd.ms-excel", excel.tipoContenido());
        assertEquals("text/csv; charset=UTF-8", csv.tipoContenido());
        var esperado = String.join(";", datos.encabezados()) + "\r\n" + String.join(";", datos.filas().getFirst()) + "\r\n";
        assertEquals(esperado, new String(csv.contenido(), StandardCharsets.UTF_8));
        try (var libro = new HSSFWorkbook(new ByteArrayInputStream(excel.contenido()))) {
            var hoja = libro.getSheet(datos.hoja());
            for (int i = 0; i < datos.encabezados().size(); i++) {
                assertEquals(datos.encabezados().get(i), hoja.getRow(0).getCell(i).getStringCellValue());
                assertEquals(datos.filas().getFirst().get(i), hoja.getRow(1).getCell(i).getStringCellValue());
            }
        }
    }

    @Test
    void springInyectaLaEstrategiaExcelAunqueExistaCsv() {
        try (var spring = new org.springframework.context.annotation.AnnotationConfigApplicationContext()) {
            spring.register(gestores.GestorDocumento.class, Planilla_de_calculo.class,
                    Planilla_archivo_csv.class, Orden_de_merito.class);
            spring.refresh();
            var contexto = spring.getBean(gestores.GestorDocumento.class);
            var candidato = new CandidatoEvaluacionDTO(2, "Núñez", "Ana", "DNI", "30123456", "PRUEBA12");
            var resultado = new ResultadoEvaluacionDTO(1L, "Evaluación", "Java", "Empresa", List.of(candidato), BigDecimal.TEN);
            assertEquals("application/vnd.ms-excel", contexto.generarPlanilla(resultado).tipoContenido());
        }
    }

    @Test
    void reporteComparativoConservaDatosDePresentacion() {
        var puesto = new PuestoListadoDTO(100, "Java", "Empresa", 0, 0);
        var fila = new ReporteCandidatoDTO.DetalleCompetenciaDTO(1L, "Java", 7, 8, 1, "APROBADO");
        var datos = new ReporteCandidatoDTO(puesto, 2, "Pérez", "Ana", "DNI", "30123456", "APROBADO",
                LocalDate.of(2026, 11, 26), List.of(fila));
        assertEquals(datos, new Reporte_candidato().generar(datos).contenido());
    }
}
