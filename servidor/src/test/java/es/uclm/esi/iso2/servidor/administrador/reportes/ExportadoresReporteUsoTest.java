package es.uclm.esi.iso2.servidor.administrador.reportes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.Resumen;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorDia;

@DisplayName("CU38 - Ficheros CSV y PDF del reporte de uso")
class ExportadoresReporteUsoTest {

    private static ReporteUso reporteConDias(int dias) {
        LocalDate desde = LocalDate.of(2026, 1, 1);
        List<UsoPorDia> porDia = new java.util.ArrayList<>();
        for (int i = 0; i < dias; i++) {
            porDia.add(new UsoPorDia(desde.plusDays(i), 1, 2));
        }
        return new ReporteUso(desde, desde.plusDays(Math.max(dias - 1, 0)), null, LocalDateTime.of(2026, 12, 13, 10, 0),
                new Resumen(1, 1, 0, 0, 2, 0), List.of(), List.of(), porDia);
    }

    @Nested
    @DisplayName("CSV")
    class Csv {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "CU11|CU11",
                "a;b|\"a;b\"",
                "dice \"hola\"|\"dice \"\"hola\"\"\""})
        @DisplayName("Entrecomilla las celdas con el separador o con comillas")
        void celdas(String valor, String esperado) {
            assertEquals(esperado, ExportadorCsvReporteUso.celda(valor));
        }

        @Test
        @DisplayName("Neutraliza las celdas que empiezan como una fórmula (inyección CSV)")
        void formulas() {
            assertAll(
                    () -> assertEquals("'=1+1", ExportadorCsvReporteUso.celda("=1+1")),
                    () -> assertEquals("'+34", ExportadorCsvReporteUso.celda("+34")),
                    () -> assertEquals("'-2", ExportadorCsvReporteUso.celda("-2")),
                    () -> assertEquals("'@SUMA", ExportadorCsvReporteUso.celda("@SUMA")),
                    () -> assertEquals("\"'=A1;B1\"", ExportadorCsvReporteUso.celda("=A1;B1")));
        }

        @Test
        @DisplayName("Una celda nula sale vacía")
        void celdaNula() {
            assertEquals("", ExportadorCsvReporteUso.celda(null));
        }

        @Test
        @DisplayName("Sin actividad, los bloques salen solo con su cabecera")
        void sinActividad() {
            String csv = ExportadorCsvReporteUso.texto(reporteConDias(0));
            assertTrue(csv.endsWith("Actividad por día\r\nDía;Inicios de sesión;Operaciones\r\n"));
        }
    }

    @Nested
    @DisplayName("PDF")
    class Pdf {

        @Test
        @DisplayName("Escapa \\, ( y ) y codifica las tildes y la ñ en WinAnsi")
        void cadenas() {
            assertAll(
                    () -> assertArrayEquals("a\\(b\\)c\\\\".getBytes(StandardCharsets.US_ASCII),
                            DocumentoPdfSencillo.cadena("a(b)c\\")),
                    () -> assertArrayEquals(new byte[] {'a', (byte) 0xF1, 'o'}, DocumentoPdfSencillo.cadena("año")),
                    () -> assertArrayEquals(new byte[] {(byte) 0xE1, (byte) 0xC9}, DocumentoPdfSencillo.cadena("áÉ")),
                    () -> assertArrayEquals(new byte[] {'?', ' '}, DocumentoPdfSencillo.cadena("中\n")));
        }

        @Test
        @DisplayName("Una línea más larga que el ancho se parte en varias")
        void lineaLarga() {
            DocumentoPdfSencillo pdf = new DocumentoPdfSencillo();
            pdf.texto("x".repeat(DocumentoPdfSencillo.MAX_CARACTERES * 2 + 1));
            assertEquals(3, pdf.paginas().get(0).size());
        }

        @Test
        @DisplayName("Si no cabe en una página, sigue en otra y el árbol las cuenta todas")
        void variasPaginas() {
            byte[] bytes = ExportadorPdfReporteUso.exportar(reporteConDias(200));
            String texto = new String(bytes, StandardCharsets.ISO_8859_1);
            int paginas = Integer.parseInt(texto.substring(texto.indexOf("/Count ") + 7,
                    texto.indexOf(" >>", texto.indexOf("/Count "))));
            assertAll(
                    () -> assertTrue(paginas >= 3),
                    () -> assertTrue(texto.contains("(Página 1 de " + paginas + ")")),
                    () -> assertTrue(texto.contains("(Página " + paginas + " de " + paginas + ")")));
        }

        @Test
        @DisplayName("Cada objeto está en la posición que dice la tabla de referencias")
        void tablaDeReferencias() {
            byte[] bytes = ExportadorPdfReporteUso.exportar(reporteConDias(80));
            String texto = new String(bytes, StandardCharsets.ISO_8859_1);
            String[] lineas = texto.substring(texto.indexOf("xref\n")).split("\n");
            int objetos = Integer.parseInt(lineas[1].split(" ")[1]);
            for (int i = 1; i < objetos; i++) {
                int posicion = Integer.parseInt(lineas[2 + i].substring(0, 10));
                assertTrue(texto.startsWith(i + " 0 obj\n", posicion), "objeto " + i);
            }
        }

        @Test
        @DisplayName("Sin actividad lo dice en vez de dejar las tablas vacías")
        void sinActividad() {
            String texto = new String(ExportadorPdfReporteUso.exportar(reporteConDias(0)), StandardCharsets.ISO_8859_1);
            assertAll(
                    () -> assertTrue(texto.contains("(Sin operaciones en el periodo.)")),
                    () -> assertTrue(texto.contains("(Sin actividad en el periodo.)")));
        }
    }
}
