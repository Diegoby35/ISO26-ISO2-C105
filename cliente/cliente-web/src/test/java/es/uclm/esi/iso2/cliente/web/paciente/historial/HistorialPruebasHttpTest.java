package es.uclm.esi.iso2.cliente.web.paciente.historial;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU07 cliente - Atención de peticiones HTTP del historial de pruebas")
class HistorialPruebasHttpTest {

    private static final String PACIENTE = FabricaHistorialPruebas.PACIENTE_EJEMPLO;

    private final HistorialPruebasControlador controlador = new HistorialPruebasControlador(
            FabricaHistorialPruebas.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                    new SolicitudRepositoryEnMemoria(), new RealizacionRepositoryEnMemoria(),
                    new InformeRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(),
                    CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                    Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneId.of("Europe/Madrid"))));

    private String get(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        HistorialPruebasHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin paciente muestra el acceso; con paciente, su historial")
    void accesoEHistorial() throws IOException {
        // Ejecutar
        String acceso = get(HistorialPruebasHttp.RUTA_HISTORIAL_PRUEBAS);
        String historial = get(HistorialPruebasHttp.RUTA_HISTORIAL_PRUEBAS + "?idPaciente=" + PACIENTE);
        String noPaciente = get(HistorialPruebasHttp.RUTA_HISTORIAL_PRUEBAS + "?idPaciente=MED-1");
        // Comprobar
        assertAll(
                () -> assertTrue(acceso.contains("Ver mi historial")),
                () -> assertFalse(acceso.contains("<table>")),
                () -> assertTrue(historial.contains("TAC abdominal con contraste")),
                () -> assertTrue(historial.contains("Ecografía abdominal")),
                () -> assertTrue(historial.contains("Radiografía de tórax")),
                () -> assertFalse(historial.contains("Resonancia")),
                () -> assertTrue(noPaciente.contains("Sin permisos")));
    }

    @Test
    @DisplayName("GET de una prueba muestra su detalle; sin prueba vuelve al historial")
    void detalle() throws IOException {
        // Ejecutar
        String informada = get(HistorialPruebasHttp.RUTA_PRUEBA + "?idPaciente=" + PACIENTE + "&idCita="
                + FabricaHistorialPruebas.PRUEBA_INFORMADA);
        String borrador = get(HistorialPruebasHttp.RUTA_PRUEBA + "?idPaciente=" + PACIENTE + "&idCita="
                + FabricaHistorialPruebas.PRUEBA_INFORME_EN_BORRADOR);
        String sinCita = get(HistorialPruebasHttp.RUTA_PRUEBA + "?idPaciente=" + PACIENTE);
        String sinPaciente = get(HistorialPruebasHttp.RUTA_PRUEBA + "?idCita=" + FabricaHistorialPruebas.PRUEBA_INFORMADA);
        // Comprobar
        assertAll(
                () -> assertTrue(informada.contains("Granuloma calcificado")),
                () -> assertTrue(informada.contains("versión 2, corregida")),
                () -> assertTrue(borrador.contains("Pendiente de informe")),
                () -> assertFalse(borrador.contains("vesícula sin litiasis")),
                () -> assertTrue(sinCita.contains("Pruebas realizadas")),
                () -> assertTrue(sinPaciente.contains("Ver mi historial")));
    }

    @Test
    @DisplayName("GET de una prueba programada o ajena muestra el error correspondiente")
    void errores() throws IOException {
        // Ejecutar
        String programada = get(HistorialPruebasHttp.RUTA_PRUEBA + "?idPaciente=" + PACIENTE + "&idCita="
                + FabricaHistorialPruebas.PRUEBA_PROGRAMADA);
        String ajena = get(HistorialPruebasHttp.RUTA_PRUEBA + "?idPaciente=" + PACIENTE + "&idCita="
                + FabricaHistorialPruebas.PRUEBA_DE_OTRO_PACIENTE);
        // Comprobar
        assertAll(
                () -> assertTrue(programada.contains("No se puede realizar la operación")),
                () -> assertTrue(ajena.contains("Sin permisos")),
                () -> assertFalse(ajena.contains("Mamografía")));
    }
}
