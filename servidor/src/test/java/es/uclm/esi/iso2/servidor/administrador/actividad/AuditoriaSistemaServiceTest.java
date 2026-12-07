package es.uclm.esi.iso2.servidor.administrador.actividad;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.IEventoSistemaRepository;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ControlAccesoAdministradorEnMemoria;

/**
 * Tests del CU34 - Auditoría de actividades del sistema (issue #21), agrupados por criterio de aceptación
 * y diseñados con clases de equivalencia (CE), valores límite (VL) y conjetura de errores (ERR).
 */
@DisplayName("CU34 - Auditoría de actividades del sistema")
class AuditoriaSistemaServiceTest {

    private static final String ADMIN = "ADMIN-1";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 3, 12, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static final EventoSistema SESION_MED1 = new EventoSistema("E-1", LocalDateTime.of(2026, 12, 1, 8, 0),
            "MED-1", TipoEventoSistema.INICIO_SESION, "SSO", "Entrada", ResultadoEvento.CORRECTO);
    private static final EventoSistema ROL_ADMIN = new EventoSistema("E-2", LocalDateTime.of(2026, 12, 1, 23, 59),
            ADMIN, TipoEventoSistema.CAMBIO_ROL, "CU33", "Rol cambiado", ResultadoEvento.CORRECTO);
    private static final EventoSistema SESION_MED2 = new EventoSistema("E-3", LocalDateTime.of(2026, 12, 2, 0, 0),
            "MED-2", TipoEventoSistema.INICIO_SESION, "SSO", "Credenciales no válidas", ResultadoEvento.DENEGADO);
    private static final EventoSistema CIERRE_MED1 = new EventoSistema("E-4", LocalDateTime.of(2026, 12, 2, 15, 0),
            "MED-1", TipoEventoSistema.CIERRE_SESION, "SSO", "Salida", ResultadoEvento.CORRECTO);

    private IEventoSistemaRepository eventos;
    private IAuditoriaSistemaService servicio;

    @BeforeEach
    void preparar() {
        eventos = new EventoSistemaRepositoryEnMemoria();
        // Se añaden desordenados para comprobar que la consulta los ordena
        List.of(ROL_ADMIN, CIERRE_MED1, SESION_MED1, SESION_MED2).forEach(eventos::anadir);
        servicio = new AuditoriaSistemaServiceImpl(new ControlAccesoAdministradorEnMemoria(Set.of(ADMIN)), eventos,
                new RegistroActividad(eventos, RELOJ));
    }

    private static DatosConsultaActividad filtros(String usuario, LocalDate desde, LocalDate hasta,
                                                  TipoEventoSistema tipo) {
        return new DatosConsultaActividad(usuario, desde, hasta, tipo);
    }

    /** Eventos que añadió el propio CU34 al registrar sus consultas. */
    private List<EventoSistema> consultasRegistradas() {
        return eventos.obtenerTodos().stream().filter(e -> "CU34".equals(e.casoDeUso())).toList();
    }

    @Nested
    @DisplayName("CA: solo el administrador del sistema consulta la auditoría")
    class Permisos {

        @Test
        @DisplayName("ERR: un usuario que no es administrador, vacío o nulo recibe SecurityException")
        void noAdministrador() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarEventos("MED-1", null)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarEventos("  ", null)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarEventos(null, null)));
        }

        @Test
        @DisplayName("Los permisos se comprueban antes que los filtros")
        void permisosAntesQueDatos() {
            // Ejecutar y comprobar: fechas no válidas, pero el error es de permisos
            assertThrows(SecurityException.class, () -> servicio.consultarEventos("MED-1",
                    filtros(null, LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1), null)));
        }
    }

    @Nested
    @DisplayName("CA: el administrador monitoriza el uso general de la plataforma")
    class Consulta {

        @Test
        @DisplayName("CE: sin filtros devuelve todos los eventos, del más reciente al más antiguo")
        void sinFiltros() {
            // Ejecutar
            ResultadoActividad resultado = servicio.consultarEventos(ADMIN, null);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(CIERRE_MED1, SESION_MED2, ROL_ADMIN, SESION_MED1), resultado.eventos()),
                    () -> assertEquals(1, resultado.eventosDenegados()),
                    () -> assertEquals(0, resultado.eventosFallidos()),
                    () -> assertNull(resultado.idUsuario()),
                    () -> assertNull(resultado.tipo()));
        }

        @Test
        @DisplayName("CE: filtra por usuario, sin distinguir mayúsculas ni espacios")
        void porUsuario() {
            // Ejecutar
            ResultadoActividad resultado = servicio.consultarEventos(ADMIN, filtros(" med-1 ", null, null, null));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(CIERRE_MED1, SESION_MED1), resultado.eventos()),
                    () -> assertEquals("med-1", resultado.idUsuario()));
        }

        @Test
        @DisplayName("CE: un usuario en blanco no filtra")
        void usuarioEnBlanco() {
            // Ejecutar
            ResultadoActividad resultado = servicio.consultarEventos(ADMIN, filtros("   ", null, null, null));
            // Comprobar
            assertEquals(4, resultado.eventos().size());
        }

        @Test
        @DisplayName("CE: filtra por tipo de evento")
        void porTipo() {
            // Ejecutar
            ResultadoActividad resultado = servicio.consultarEventos(ADMIN,
                    filtros(null, null, null, TipoEventoSistema.INICIO_SESION));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(SESION_MED2, SESION_MED1), resultado.eventos()),
                    () -> assertEquals(TipoEventoSistema.INICIO_SESION, resultado.tipo()));
        }

        @Test
        @DisplayName("VL: el rango de fechas incluye el primer y el último día (23:59 y 00:00 en la frontera)")
        void rangoDeFechasIncluyeLimites() {
            // Ejecutar
            ResultadoActividad soloDia1 = servicio.consultarEventos(ADMIN,
                    filtros(null, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), null));
            // Se limita al usuario MED-2 porque, sin usuario, entrarían también las consultas anteriores
            // de este mismo test, que se registran hoy (día 3)
            ResultadoActividad desdeDia2 = servicio.consultarEventos(ADMIN,
                    filtros("MED-2", LocalDate.of(2026, 12, 2), null, null));
            ResultadoActividad hastaDia1 = servicio.consultarEventos(ADMIN,
                    filtros(null, null, LocalDate.of(2026, 12, 1), null));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(ROL_ADMIN, SESION_MED1), soloDia1.eventos()),
                    () -> assertEquals(List.of(SESION_MED2), desdeDia2.eventos()),
                    () -> assertEquals(List.of(ROL_ADMIN, SESION_MED1), hastaDia1.eventos()));
        }

        @Test
        @DisplayName("CE: combina usuario, fechas y tipo")
        void filtrosCombinados() {
            // Ejecutar
            ResultadoActividad resultado = servicio.consultarEventos(ADMIN, filtros("MED-1",
                    LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 2), TipoEventoSistema.CIERRE_SESION));
            // Comprobar
            assertEquals(List.of(CIERRE_MED1), resultado.eventos());
        }

        @Test
        @DisplayName("CE: sin coincidencias devuelve una lista vacía")
        void sinCoincidencias() {
            // Ejecutar
            ResultadoActividad resultado = servicio.consultarEventos(ADMIN, filtros("PAC-9", null, null, null));
            // Comprobar
            assertTrue(resultado.eventos().isEmpty());
        }

        @Test
        @DisplayName("ERR: una fecha inicial posterior a la final se rechaza con IllegalArgumentException")
        void fechasInvertidas() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarEventos(ADMIN,
                    filtros(null, LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1), null)));
        }
    }

    @Nested
    @DisplayName("CA: los registros de auditoría son inmutables (solo lectura)")
    class Inmutabilidad {

        @Test
        @DisplayName("La lista del resultado no se puede modificar y los eventos no cambian tras consultar")
        void resultadoDeSoloLectura() {
            // Ejecutar
            ResultadoActividad resultado = servicio.consultarEventos(ADMIN, null);
            // Comprobar
            assertAll(
                    () -> assertThrows(UnsupportedOperationException.class, () -> resultado.eventos().clear()),
                    () -> assertTrue(eventos.obtenerTodos().containsAll(
                            List.of(SESION_MED1, ROL_ADMIN, SESION_MED2, CIERRE_MED1))));
        }
    }

    @Nested
    @DisplayName("CA: el sistema registra automáticamente las consultas a la auditoría")
    class AuditoriaDeLaAuditoria {

        @Test
        @DisplayName("Una consulta correcta queda registrada y no aparece en su propio resultado")
        void consultaCorrectaRegistrada() {
            // Ejecutar
            ResultadoActividad primera = servicio.consultarEventos(ADMIN, null);
            ResultadoActividad segunda = servicio.consultarEventos(ADMIN,
                    filtros(null, null, null, TipoEventoSistema.CONSULTA_AUDITORIA));
            // Comprobar
            EventoSistema registrada = consultasRegistradas().get(0);
            assertAll(
                    () -> assertEquals(4, primera.eventos().size()),
                    () -> assertEquals(List.of(registrada), segunda.eventos()),
                    () -> assertEquals(ADMIN, registrada.idUsuario()),
                    () -> assertEquals(TipoEventoSistema.CONSULTA_AUDITORIA, registrada.tipo()),
                    () -> assertEquals(ResultadoEvento.CORRECTO, registrada.resultado()),
                    () -> assertEquals("Consulta de 4 eventos", registrada.detalle()),
                    () -> assertEquals(AHORA, registrada.fechaHora()));
        }

        @Test
        @DisplayName("ERR: una consulta denegada queda como DENEGADO y una con fechas no válidas como FALLIDO")
        void rechazosRegistrados() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> servicio.consultarEventos("MED-2", null));
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarEventos(ADMIN,
                    filtros(null, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1), null)));
            // Comprobar
            List<EventoSistema> registradas = consultasRegistradas();
            assertAll(
                    () -> assertEquals(2, registradas.size()),
                    () -> assertEquals("MED-2", registradas.get(0).idUsuario()),
                    () -> assertEquals(ResultadoEvento.DENEGADO, registradas.get(0).resultado()),
                    () -> assertEquals(ResultadoEvento.FALLIDO, registradas.get(1).resultado()));
        }
    }

    @Test
    @DisplayName("ERR: el servicio exige sus dependencias")
    void dependenciasObligatorias() {
        // Preparar
        ControlAccesoAdministradorEnMemoria control = new ControlAccesoAdministradorEnMemoria(Set.of(ADMIN));
        RegistroActividad registro = new RegistroActividad(eventos, RELOJ);
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new AuditoriaSistemaServiceImpl(null, eventos, registro)),
                () -> assertThrows(NullPointerException.class, () -> new AuditoriaSistemaServiceImpl(control, null, registro)),
                () -> assertThrows(NullPointerException.class, () -> new AuditoriaSistemaServiceImpl(control, eventos, null)));
    }
}
