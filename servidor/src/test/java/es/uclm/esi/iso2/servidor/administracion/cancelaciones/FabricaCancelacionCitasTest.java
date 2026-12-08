package es.uclm.esi.iso2.servidor.administracion.cancelaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;

@DisplayName("CU26 - Fábrica con datos de ejemplo (Servidor)")
class FabricaCancelacionCitasTest {

    @Test
    @DisplayName("CE: el paciente de ejemplo tiene dos citas cancelables y la realizada no se puede cancelar")
    void datosDeEjemplo() {
        // Preparar
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        Clock reloj = Clock.fixed(Instant.parse("2026-11-30T09:00:00Z"), ZoneId.of("Europe/Madrid"));
        // Ejecutar
        ICancelacionCitasService servicio = FabricaCancelacionCitas.crearConDatosDeEjemplo(citas,
                new CancelacionRepositoryEnMemoria(), reloj);
        ResultadoCitasPaciente resultado = servicio.consultarCitasPaciente(FabricaCancelacionCitas.ADMINISTRATIVO_EJEMPLO,
                FabricaCancelacionCitas.PACIENTE_EJEMPLO);
        // Comprobar
        assertAll(
                () -> assertEquals(List.of(FabricaCancelacionCitas.CITA_CONSULTA, FabricaCancelacionCitas.CITA_PRUEBA),
                        resultado.cancelables().stream().map(ResultadoCitaCancelable::idCita).toList()),
                () -> assertEquals(3, citas.buscarPorPaciente(FabricaCancelacionCitas.PACIENTE_EJEMPLO).size()),
                () -> assertThrows(IllegalStateException.class, () -> servicio.cancelarCita(
                        FabricaCancelacionCitas.ADMINISTRATIVO_EJEMPLO,
                        new DatosCancelacion(FabricaCancelacionCitas.CITA_REALIZADA, "Motivo"))));
    }

    @Test
    @DisplayName("CE: la variante sin parámetros crea un servicio listo para usar")
    void sinParametros() {
        // Ejecutar
        ResultadoCitasPaciente resultado = FabricaCancelacionCitas.crearConDatosDeEjemplo()
                .consultarCitasPaciente(FabricaCancelacionCitas.ADMINISTRATIVO_EJEMPLO, FabricaCancelacionCitas.PACIENTE_EJEMPLO);
        // Comprobar
        assertTrue(resultado.cancelables().size() >= 2);
    }
}
