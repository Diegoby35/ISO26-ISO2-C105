package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

@DisplayName("CU22 cliente - Exportación a CSV de las estadísticas de solicitudes")
class ExportadorCsvEstadisticasSolicitudesTest {

    @Test
    @DisplayName("CE: el nombre del fichero lleva el periodo")
    void nombreFichero() {
        assertEquals("estadisticas-solicitudes_2026-12-01_2026-12-09.csv",
                ExportadorCsvEstadisticasSolicitudes.nombreFichero(EstadisticasDePrueba.estadisticas()));
    }

    @Test
    @DisplayName("CE: exporta cada bloque con punto y coma y coma decimal")
    void exporta() {
        // Ejecutar
        String csv = ExportadorCsvEstadisticasSolicitudes.exportar(EstadisticasDePrueba.estadisticas());

        // Comprobar
        assertAll(
                () -> assertTrue(csv.startsWith("Estadísticas de solicitudes;Desde;Hasta;Tipo de prueba;Prioridad;")),
                () -> assertTrue(csv.contains(";01/12/2026;09/12/2026;Todos;Todas;09/12/2026 10:30\n")),
                () -> assertTrue(csv.contains(";1;2;3;4;5;15\n")),
                () -> assertTrue(csv.contains("Urgente;4;3;1,5;2;2,3;1;3,0;3\n")),
                () -> assertTrue(csv.contains("TAC abdominal;TAC-ABD;TAC;3;2;1\n")),
                () -> assertTrue(csv.contains("'=RETIRADA;'=RETIRADA;;1;0;0\n")),
                () -> assertTrue(csv.endsWith(";2;4;3;1;75,0\n")));
    }

    @Test
    @DisplayName("CE: con filtros aplicados exporta el tipo y el nombre de la prioridad")
    void conFiltros() {
        // Preparar
        ResultadoEstadisticasSolicitudes e = EstadisticasDePrueba.estadisticas(List.of(), "ECO-ABD",
                Prioridad.ORDINARIA);

        // Ejecutar y comprobar
        assertTrue(ExportadorCsvEstadisticasSolicitudes.exportar(e).contains(";ECO-ABD;Ordinaria;"));
    }

    @Test
    @DisplayName("ERR: neutraliza fórmulas y entrecomilla separadores y comillas (inyección CSV)")
    void celda() {
        assertAll(
                () -> assertEquals("texto", ExportadorCsvEstadisticasSolicitudes.celda("texto")),
                () -> assertEquals("'=SUMA(A1)", ExportadorCsvEstadisticasSolicitudes.celda("=SUMA(A1)")),
                () -> assertEquals("'+1", ExportadorCsvEstadisticasSolicitudes.celda("+1")),
                () -> assertEquals("'-1", ExportadorCsvEstadisticasSolicitudes.celda("-1")),
                () -> assertEquals("'@x", ExportadorCsvEstadisticasSolicitudes.celda("@x")),
                () -> assertEquals("\"a;b\"", ExportadorCsvEstadisticasSolicitudes.celda("a;b")),
                () -> assertEquals("\"di \"\"hola\"\"\"", ExportadorCsvEstadisticasSolicitudes.celda("di \"hola\"")));
    }

    @Test
    @DisplayName("VL: null y vacío se exportan como celda vacía; los saltos de línea se entrecomillan")
    void celdasLimite() {
        assertAll(
                () -> assertEquals("", ExportadorCsvEstadisticasSolicitudes.celda(null)),
                () -> assertEquals("", ExportadorCsvEstadisticasSolicitudes.celda("")),
                () -> assertEquals("\"a\nb\"", ExportadorCsvEstadisticasSolicitudes.celda("a\nb")),
                () -> assertEquals("\"a\rb\"", ExportadorCsvEstadisticasSolicitudes.celda("a\rb")));
    }
}
