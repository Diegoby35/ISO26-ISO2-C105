package es.uclm.esi.iso2.servidor.administracion.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.ParametrosCitacionEnMemoria;

/**
 * Tests del horario de citación que configura el administrador (CU32, D-25) aplicado a la citación del
 * CU25. Van aparte de los tests del CU25 para no mezclarlos: el CU25 sigue igual si no se le pasa horario.
 */
@DisplayName("CU32 - Horario de citación aplicado al CU25")
class GestionCitasHorarioCitacionTest {

    private static final String ADMINISTRATIVO = "ADMVO-1";
    /** Lunes 23 de noviembre de 2026 a las 7:00 (UTC). */
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 23).atTime(7, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final LocalDate MARTES = LocalDate.of(2026, 11, 24);
    private static final LocalDate SABADO = LocalDate.of(2026, 11, 28);

    private ParametrosCitacionEnMemoria parametros;
    private IGestionCitasAdminService service;

    @BeforeEach
    void setUp() {
        parametros = new ParametrosCitacionEnMemoria(HorarioCitacion.deEjemplo());
        service = new GestionCitasAdminServiceImpl(new CitaRepositoryEnMemoria(),
                Set.of(ADMINISTRATIVO)::contains, RELOJ, parametros);
    }

    private static DatosCrearCita prueba(String idPaciente, java.time.LocalDateTime fechaHora) {
        return new DatosCrearCita(idPaciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1", fechaHora);
    }

    @Test
    @DisplayName("VL: programa a la hora de apertura y rechaza a la de cierre")
    void programarEnLosLimites() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(EstadoCita.PROGRAMADA,
                        service.programarCita(ADMINISTRATIVO, prueba("PAC-1", MARTES.atTime(8, 0))).getEstado()),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.programarCita(ADMINISTRATIVO, prueba("PAC-2", MARTES.atTime(20, 0)))),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.programarCita(ADMINISTRATIVO, prueba("PAC-2", MARTES.atTime(7, 59)))));
    }

    @Test
    @DisplayName("CE: rechaza programar en un día que no es laborable, con un mensaje que lo explica")
    void programarEnDiaNoLaborable() {
        // Ejecutar
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.programarCita(ADMINISTRATIVO, prueba("PAC-1", SABADO.atTime(10, 0))));
        // Comprobar
        assertTrue(error.getMessage().contains("fuera del horario de citación"));
    }

    @Test
    @DisplayName("CE: la reprogramación también respeta el horario vigente")
    void reprogramarFueraDelHorario() {
        // Preparar
        String idCita = service.programarCita(ADMINISTRATIVO, prueba("PAC-1", MARTES.atTime(10, 0))).getIdCita();
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.reprogramarCita(ADMINISTRATIVO, idCita, SABADO.atTime(10, 0))),
                () -> assertEquals(MARTES.plusDays(1).atTime(9, 0),
                        service.reprogramarCita(ADMINISTRATIVO, idCita, MARTES.plusDays(1).atTime(9, 0)).getFechaHora()));
    }

    @Test
    @DisplayName("CE: un cambio de horario se aplica a la siguiente operación sin volver a crear el servicio")
    void cambioDeHorarioAlMomento() {
        // Preparar
        assertThrows(IllegalArgumentException.class,
                () -> service.programarCita(ADMINISTRATIVO, prueba("PAC-1", SABADO.atTime(10, 0))));
        // Ejecutar
        parametros.guardarHorario(new HorarioCitacion(EnumSet.of(DayOfWeek.SATURDAY), LocalTime.of(9, 0), LocalTime.of(14, 0)));
        // Comprobar
        assertEquals(EstadoCita.PROGRAMADA,
                service.programarCita(ADMINISTRATIVO, prueba("PAC-1", SABADO.atTime(10, 0))).getEstado());
    }

    @Test
    @DisplayName("ERR: el horario se comprueba después de los permisos y de los datos obligatorios")
    void ordenDeLasComprobaciones() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(SecurityException.class,
                        () -> service.programarCita("MED-1", prueba("PAC-1", SABADO.atTime(10, 0)))),
                () -> assertTrue(assertThrows(IllegalArgumentException.class,
                        () -> service.programarCita(ADMINISTRATIVO, prueba("PAC-1", LocalDate.of(2026, 11, 21).atTime(10, 0))))
                        .getMessage().contains("pasado")));
    }

    @Test
    @DisplayName("CE: sin parámetros de citación, el CU25 no restringe el horario (comportamiento anterior)")
    void sinParametrosNoRestringe() {
        // Preparar
        IGestionCitasAdminService sinHorario = new GestionCitasAdminServiceImpl(new CitaRepositoryEnMemoria(),
                Set.of(ADMINISTRATIVO)::contains, RELOJ);
        // Ejecutar y comprobar
        assertEquals(EstadoCita.PROGRAMADA,
                sinHorario.programarCita(ADMINISTRATIVO, prueba("PAC-1", SABADO.atTime(23, 30))).getEstado());
    }

    @Test
    @DisplayName("ERR: no admite parámetros de citación nulos")
    void parametrosNulos() {
        // Ejecutar y comprobar
        assertThrows(NullPointerException.class, () -> new GestionCitasAdminServiceImpl(new CitaRepositoryEnMemoria(),
                Set.of(ADMINISTRATIVO)::contains, RELOJ, null));
    }
}
