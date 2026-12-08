package es.uclm.esi.iso2.servidor.administrador.actividad;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;

/** Tests de la fábrica del CU34 con sus datos de ejemplo. */
@DisplayName("CU34 - Fábrica de la auditoría del sistema")
class FabricaAuditoriaSistemaTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 3).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("Monta el servicio con eventos de ejemplo de sesión y de administración, con anomalías")
    void datosDeEjemplo() {
        // Ejecutar
        ResultadoActividad todos = FabricaAuditoriaSistema.crearConDatosDeEjemplo(
                new EventoSistemaRepositoryEnMemoria(), RELOJ).consultarEventos(FabricaAuditoriaSistema.ADMINISTRADOR_EJEMPLO, null);
        // Comprobar
        assertAll(
                () -> assertEquals(7, todos.eventos().size()),
                () -> assertEquals(2, todos.eventosDenegados()),
                () -> assertEquals(TipoEventoSistema.CIERRE_SESION, todos.eventos().get(0).tipo()),
                () -> assertEquals(LocalDate.of(2026, 11, 30), todos.eventos().get(6).fechaHora().toLocalDate()));
    }

    @Test
    @DisplayName("La variante sin argumentos también exige ser administrador")
    void variantePorDefecto() {
        // Ejecutar
        IAuditoriaSistemaService servicio = FabricaAuditoriaSistema.crearConDatosDeEjemplo();
        // Comprobar
        assertAll(
                () -> assertFalse(servicio.consultarEventos("ADMIN-1", null).eventos().isEmpty()),
                () -> assertThrows(SecurityException.class, () -> servicio.consultarEventos("MED-1", null)));
    }
}
