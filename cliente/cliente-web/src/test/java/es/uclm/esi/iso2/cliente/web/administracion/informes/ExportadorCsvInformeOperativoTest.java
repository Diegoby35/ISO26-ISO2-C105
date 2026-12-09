package es.uclm.esi.iso2.cliente.web.administracion.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CU31 cliente - Exportación del informe operativo a CSV")
class ExportadorCsvInformeOperativoTest {

    @Test
    @DisplayName("CE: exporta cada sección con punto y coma y coma decimal")
    void exporta() {
        // Ejecutar
        String csv = ExportadorCsvInformeOperativo.exportar(InformeDePrueba.informe());
        // Comprobar
        assertAll(
                () -> assertTrue(csv.startsWith("Informe operativo;Desde;Hasta;Médico;Tipo de prueba;Generado\n")),
                () -> assertTrue(csv.contains(";01/12/2026;09/12/2026;Todos;Todos;09/12/2026 10:00\n")),
                () -> assertTrue(csv.contains(";2;3;1;6;25,0\n")),
                () -> assertTrue(csv.contains("Cancelaciones;Por el paciente;Por el administrativo;Sin registro;Total\n;1;0;0;1\n")),
                () -> assertTrue(csv.contains("MED-1;1;2;1;4;7\n")),
                () -> assertTrue(csv.contains("AG-1;09/12/2026;SALA-ECO-1;ECOGRAFIA;MED-2;4;1;2;1;66,7\n")),
                () -> assertTrue(csv.contains(";2;5,5;9;1;0;1;3;7,3\n")),
                () -> assertTrue(csv.contains(";09/12/2026 09:10;SALA-ECO-1;TECNICA;LEVE\n")));
    }

    @Test
    @DisplayName("VL: el nombre del fichero lleva el periodo")
    void nombre() {
        // Ejecutar y comprobar
        assertEquals("informe-operativo_2026-12-01_2026-12-09.csv",
                ExportadorCsvInformeOperativo.nombreFichero(InformeDePrueba.informe()));
    }

    @Test
    @DisplayName("ERR: entrecomilla los separadores y neutraliza las fórmulas (inyección CSV)")
    void celdas() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("\"a;b\"", ExportadorCsvInformeOperativo.celda("a;b")),
                () -> assertEquals("\"di \"\"hola\"\"\"", ExportadorCsvInformeOperativo.celda("di \"hola\"")),
                () -> assertEquals("'=1+1", ExportadorCsvInformeOperativo.celda("=1+1")),
                () -> assertEquals("'@SUMA", ExportadorCsvInformeOperativo.celda("@SUMA")),
                () -> assertEquals("\"'-2;3\"", ExportadorCsvInformeOperativo.celda("-2;3")),
                () -> assertEquals("", ExportadorCsvInformeOperativo.celda(null)),
                () -> assertTrue(ExportadorCsvInformeOperativo.exportar(InformeDePrueba.informe("=HYPERLINK(1)", "SALA"))
                        .contains("'=HYPERLINK(1);")));
    }
}
