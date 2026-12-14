package es.uclm.esi.iso2.servidor.administrador.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.RecordComponent;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ControlAccesoAdministradorEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU37 - Estadísticas globales del servicio")
class EstadisticasGlobalesServiceTest {

    private static final String ADMINISTRADOR = "ADMIN-1";
    private static final LocalDate HOY = LocalDate.of(2026, 12, 13);

    private final SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();
    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private final IEstadisticasGlobalesService servicio = new EstadisticasGlobalesServiceImpl(
            new ControlAccesoAdministradorEnMemoria(Set.of(ADMINISTRADOR)), solicitudes, citas,
            CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
            Map.of("ADMIN-1", Rol.ADMINISTRADOR, "ADMVO-1", Rol.ADMINISTRATIVO,
                    "MED-1", Rol.MEDICO, "MED-2", Rol.MEDICO, "PAC-1", Rol.PACIENTE, "PAC-2", Rol.PACIENTE),
            Clock.fixed(HOY.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    private void solicitud(String id, String codigo, LocalDate fecha, EstadoSolicitud estado) {
        solicitudes.guardar(new SolicitudPruebaDiagnostica(id, "PAC-1", "MED-1", codigo, "Indicación",
                "Justificación", Prioridad.ORDINARIA, fecha.atTime(9, 0), estado));
    }

    private void cita(String id, LocalDate fecha, EstadoCita estado) {
        citas.guardar(new Cita(id, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                fecha.atTime(10, 0), estado));
    }

    @Nested
    @DisplayName("CA1 - Solo un administrador consulta los indicadores globales")
    class ControlDeAcceso {

        @Test
        @DisplayName("ERR: rechaza usuarios vacíos y no administradores antes de calcular")
        void rechazaUsuariosSinPermiso() {
            assertThrows(SecurityException.class, () -> servicio.consultarEstadisticas(null));
            assertThrows(SecurityException.class, () -> servicio.consultarEstadisticas("  "));
            assertThrows(SecurityException.class, () -> servicio.consultarEstadisticas("MED-1"));
        }
    }

    @Nested
    @DisplayName("CA2 - Agrega los ámbitos del sistema sin revelar registros individuales")
    class AgregacionGlobal {

        @Test
        @DisplayName("resume estados históricos y distribuye usuarios por rol")
        void resumeEstadosYRoles() {
            // Preparar
            solicitud("S-1", "RX-TORAX", HOY, EstadoSolicitud.PENDIENTE);
            solicitud("S-2", "RX-TORAX", HOY, EstadoSolicitud.REALIZADA);
            solicitud("S-3", "TAC-ABD", HOY, EstadoSolicitud.CANCELADA);
            cita("C-1", HOY, EstadoCita.PROGRAMADA);
            cita("C-2", HOY, EstadoCita.REALIZADA);

            // Ejecutar
            ResultadoEstadisticasGlobales resultado = servicio.consultarEstadisticas(ADMINISTRADOR);

            // Comprobar
            assertEquals(HOY, resultado.generadoEn());
            assertEquals(2, resultado.usuariosPorRol().stream()
                    .filter(u -> u.rol() == Rol.MEDICO).findFirst().orElseThrow().cantidad());
            assertEquals(2, resultado.usuariosPorRol().stream()
                    .filter(u -> u.rol() == Rol.PACIENTE).findFirst().orElseThrow().cantidad());
            assertEquals(1, resultado.solicitudesPorEstado().stream()
                    .filter(s -> s.estado() == EstadoSolicitud.REALIZADA).findFirst().orElseThrow().cantidad());
            assertEquals(1, resultado.citasPorEstado().stream()
                    .filter(c -> c.estado() == EstadoCita.REALIZADA).findFirst().orElseThrow().cantidad());
            assertEquals(2, resultado.usoPorTipo().get(0).solicitudes());
            assertFalse(List.of(ResultadoEstadisticasGlobales.class.getRecordComponents()).stream()
                    .map(RecordComponent::getName)
                    .anyMatch(nombre -> nombre.startsWith("id") || nombre.contains("Paciente")));
        }

        @Test
        @DisplayName("calcula doce meses, incluye el inicio y hoy, y excluye fechas fuera del periodo")
        void tendenciaDoceMeses() {
            // Preparar
            LocalDate inicio = LocalDate.of(2026, 1, 1);
            solicitud("S-ANTERIOR", "RX-TORAX", inicio.minusDays(1), EstadoSolicitud.PENDIENTE);
            solicitud("S-INICIO", "RX-TORAX", inicio, EstadoSolicitud.PENDIENTE);
            solicitud("S-HOY", "TAC-ABD", HOY, EstadoSolicitud.CITADA);
            solicitud("S-FUTURA", "TAC-ABD", HOY.plusDays(1), EstadoSolicitud.PENDIENTE);
            cita("C-HOY", HOY, EstadoCita.PROGRAMADA);
            cita("C-FUTURA", HOY.plusDays(1), EstadoCita.PROGRAMADA);

            // Ejecutar
            ResultadoEstadisticasGlobales resultado = servicio.consultarEstadisticas(ADMINISTRADOR);

            // Comprobar
            assertEquals(inicio, resultado.desdeTendencia());
            assertEquals(12, resultado.tendenciaMensual().size());
            assertEquals(1, resultado.tendenciaMensual().get(0).solicitudes());
            assertEquals(1, resultado.tendenciaMensual().get(11).solicitudes());
            assertEquals(1, resultado.tendenciaMensual().get(11).citas());
            assertEquals(2, resultado.usoPorTipo().stream().mapToInt(
                    ResultadoEstadisticasGlobales.UsoTipoPrueba::solicitudes).sum());
        }

        @Test
        @DisplayName("no divide por cero si no hay actividad")
        void sinActividad() {
            // Ejecutar
            ResultadoEstadisticasGlobales resultado = servicio.consultarEstadisticas(ADMINISTRADOR);

            // Comprobar
            assertEquals(12, resultado.tendenciaMensual().size());
            assertTrue(resultado.tendenciaMensual().stream()
                    .allMatch(m -> m.porcentajeSolicitudes() == 0 && m.porcentajeCitas() == 0));
            assertTrue(resultado.usoPorTipo().isEmpty());
        }
    }
}
