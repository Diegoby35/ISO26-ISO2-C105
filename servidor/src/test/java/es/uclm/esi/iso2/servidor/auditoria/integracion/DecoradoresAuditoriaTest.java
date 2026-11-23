package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.citas.DatosCrearCita;
import es.uclm.esi.iso2.servidor.administracion.citas.IGestionCitasAdminService;
import es.uclm.esi.iso2.servidor.administracion.citas.ResultadoCita;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.medico.realizacion.DatosRealizacion;
import es.uclm.esi.iso2.servidor.medico.realizacion.IRegistroRealizacionService;
import es.uclm.esi.iso2.servidor.medico.realizacion.ResultadoRealizacion;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosModificacionSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IGestionSolicitudesService;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ISolicitudPruebasService;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoGestionSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests de los decoradores que auditan el CU11, el CU14, el CU20 y el CU25 sin cambiar su código (CU35, D-22).
 * Los servicios auditados se sustituyen por dobles escritos a mano que devuelven o lanzan lo que se indique.
 */
@DisplayName("CU35 - Decoradores de auditoría de los casos de uso clínicos")
class DecoradoresAuditoriaTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 23, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria registro;
    private IAuditoriaClinica auditoria;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        auditoria = new AuditoriaClinica(registro, RELOJ);
    }

    /** Doble común: devuelve lo que diga el proveedor o lanza el error indicado. */
    private static <T> T responder(RuntimeException error, Supplier<T> valor) {
        if (error != null) {
            throw error;
        }
        return valor.get();
    }

    private AccesoClinico unicaTraza() {
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertEquals(1, trazas.size(), "Se esperaba exactamente una traza");
        return trazas.get(0);
    }

    @Nested
    @DisplayName("CU11 - Solicitud de pruebas")
    class SolicitudDePruebas {

        private RuntimeException error;
        private final ISolicitudPruebasService real = new ISolicitudPruebasService() {
            @Override
            public ResultadoSolicitud solicitarPrueba(String idMedico, DatosSolicitud datos) {
                return responder(error, () -> new ResultadoSolicitud("SOL-9", EstadoSolicitud.PENDIENTE,
                        RequisitosPrueba.ninguno()));
            }

            @Override
            public List<TipoPrueba> consultarCatalogo() {
                return List.of();
            }
        };
        private final DatosSolicitud datos =
                new DatosSolicitud("PAC-1", "MAMO", "Cribado", "Control", Prioridad.ORDINARIA);

        private ISolicitudPruebasService auditado() {
            return new SolicitudPruebasServiceAuditado(real, auditoria);
        }

        @Test
        @DisplayName("CE: una solicitud creada se traza como CREAR permitido con su paciente y su id")
        void creacionPermitida() {
            // Ejecutar
            ResultadoSolicitud resultado = auditado().solicitarPrueba("MED-1", datos);
            // Comprobar
            AccesoClinico traza = unicaTraza();
            assertAll(
                    () -> assertEquals("SOL-9", resultado.idSolicitud()),
                    () -> assertEquals("CU11", traza.casoDeUso()),
                    () -> assertEquals("MED-1", traza.idUsuario()),
                    () -> assertEquals("PAC-1", traza.idPaciente()),
                    () -> assertEquals("SOL-9", traza.idRecurso()),
                    () -> assertEquals(TipoRecursoClinico.SOLICITUD_PRUEBA, traza.recurso()),
                    () -> assertEquals(OperacionClinica.CREAR, traza.operacion()),
                    () -> assertEquals(ResultadoAcceso.PERMITIDO, traza.resultado()));
        }

        @Test
        @DisplayName("ERR: si se rechaza por permisos se traza como DENEGADO y la excepción sigue su camino")
        void creacionDenegada() {
            // Preparar
            SecurityException rechazo = new SecurityException("No está a su cargo");
            error = rechazo;
            // Ejecutar
            SecurityException lanzada = assertThrows(SecurityException.class,
                    () -> auditado().solicitarPrueba("MED-2", datos));
            // Comprobar
            AccesoClinico traza = unicaTraza();
            assertAll(
                    () -> assertSame(rechazo, lanzada),
                    () -> assertEquals(ResultadoAcceso.DENEGADO, traza.resultado()),
                    () -> assertEquals("PAC-1", traza.idPaciente()),
                    () -> assertNull(traza.idRecurso()));
        }

        @Test
        @DisplayName("ERR: los errores de datos no se trazan (no se toca ningún dato clínico)")
        void erroresDeDatosNoSeTrazan() {
            // Preparar
            error = new IllegalArgumentException("Falta la justificación");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> auditado().solicitarPrueba("MED-1", null)),
                    () -> assertTrue(auditado().consultarCatalogo().isEmpty()),
                    () -> assertTrue(registro.obtenerTodas().isEmpty()));
        }
    }

    @Nested
    @DisplayName("CU14 - Gestión de solicitudes")
    class GestionDeSolicitudes {

        private RuntimeException error;
        private final SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();

        private ResultadoGestionSolicitud solicitud(String id, String idPaciente) {
            return new ResultadoGestionSolicitud(id, idPaciente, "MAMO", "Mamografía", "Cribado", "Control",
                    Prioridad.ORDINARIA, AHORA, EstadoSolicitud.PENDIENTE, true);
        }

        private final IGestionSolicitudesService real = new IGestionSolicitudesService() {
            @Override
            public List<ResultadoGestionSolicitud> consultarSolicitudes(String idMedico) {
                return responder(error, () -> List.of(solicitud("SOL-1", "PAC-1"), solicitud("SOL-2", "PAC-3")));
            }

            @Override
            public ResultadoGestionSolicitud consultarSolicitud(String idMedico, String idSolicitud) {
                return responder(error, () -> solicitud(idSolicitud, "PAC-1"));
            }

            @Override
            public ResultadoGestionSolicitud modificarSolicitud(String idMedico, DatosModificacionSolicitud datos) {
                return responder(error, () -> solicitud(datos.idSolicitud(), "PAC-1"));
            }

            @Override
            public ResultadoGestionSolicitud eliminarSolicitud(String idMedico, String idSolicitud) {
                return responder(error, () -> solicitud(idSolicitud, "PAC-1"));
            }

            @Override
            public List<TipoPrueba> consultarCatalogo() {
                return List.of();
            }
        };

        private IGestionSolicitudesService auditado() {
            return new GestionSolicitudesServiceAuditado(real, auditoria, solicitudes);
        }

        @Test
        @DisplayName("CE: consultar el listado deja una traza CONSULTAR por cada solicitud mostrada")
        void listadoTrazaCadaSolicitud() {
            // Ejecutar
            auditado().consultarSolicitudes("MED-1");
            // Comprobar
            List<AccesoClinico> trazas = registro.obtenerTodas();
            assertAll(
                    () -> assertEquals(2, trazas.size()),
                    () -> assertEquals("PAC-1", trazas.get(0).idPaciente()),
                    () -> assertEquals("PAC-3", trazas.get(1).idPaciente()),
                    () -> assertTrue(trazas.stream().allMatch(t -> t.operacion() == OperacionClinica.CONSULTAR)));
        }

        @Test
        @DisplayName("CE: consultar, modificar y eliminar se trazan como CONSULTAR, MODIFICAR y MODIFICAR")
        void operacionesSobreUnaSolicitud() {
            // Ejecutar
            auditado().consultarSolicitud("MED-1", "SOL-1");
            auditado().modificarSolicitud("MED-1",
                    new DatosModificacionSolicitud("SOL-1", "MAMO", "x", "y", Prioridad.URGENTE));
            auditado().eliminarSolicitud("MED-1", "SOL-1");
            // Comprobar
            List<AccesoClinico> trazas = registro.obtenerTodas();
            assertAll(
                    () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.MODIFICAR,
                            OperacionClinica.MODIFICAR), trazas.stream().map(AccesoClinico::operacion).toList()),
                    () -> assertTrue(trazas.stream().allMatch(t -> "CU14".equals(t.casoDeUso())
                            && "SOL-1".equals(t.idRecurso()) && !t.denegado())));
        }

        @Test
        @DisplayName("ERR: un acceso denegado a una solicitud ajena se traza con el paciente de la solicitud")
        void denegadoConPacienteDeLaSolicitud() {
            // Preparar: la solicitud existe y es de PAC-2
            solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-7", "PAC-2", "MED-2", "MAMO", "x", "y",
                    Prioridad.ORDINARIA, AHORA, EstadoSolicitud.PENDIENTE));
            error = new SecurityException("No es suya");
            // Ejecutar
            assertThrows(SecurityException.class, () -> auditado().consultarSolicitud("MED-1", " SOL-7 "));
            // Comprobar
            AccesoClinico traza = unicaTraza();
            assertAll(
                    () -> assertEquals(ResultadoAcceso.DENEGADO, traza.resultado()),
                    () -> assertEquals("PAC-2", traza.idPaciente()),
                    () -> assertEquals("SOL-7", traza.idRecurso()));
        }

        @Test
        @DisplayName("ERR: denegados sin solicitud conocida o sin permisos de médico quedan sin paciente")
        void denegadosSinPaciente() {
            // Preparar
            error = new SecurityException("No es médico");
            // Ejecutar
            assertThrows(SecurityException.class, () -> auditado().consultarSolicitudes("ADM-1"));
            assertThrows(SecurityException.class, () -> auditado().eliminarSolicitud("MED-1", "SOL-99"));
            assertThrows(SecurityException.class, () -> auditado().modificarSolicitud("MED-1", null));
            // Comprobar
            List<AccesoClinico> trazas = registro.obtenerTodas();
            assertAll(
                    () -> assertEquals(3, trazas.size()),
                    () -> assertTrue(trazas.stream().allMatch(t -> t.denegado() && t.idPaciente() == null)));
        }

        @Test
        @DisplayName("ERR: los conflictos de estado no se trazan y el catálogo no se audita")
        void conflictosNoSeTrazan() {
            // Preparar
            error = new IllegalStateException("Ya no está pendiente");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> auditado().eliminarSolicitud("MED-1", "SOL-1")),
                    () -> assertTrue(auditado().consultarCatalogo().isEmpty()),
                    () -> assertTrue(registro.obtenerTodas().isEmpty()));
        }
    }

    @Nested
    @DisplayName("CU25 - Gestión de citas por el administrativo")
    class GestionDeCitas {

        private RuntimeException error;
        private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();

        private static ResultadoCita cita(String id, String idPaciente) {
            return new ResultadoCita(id, idPaciente, TipoCita.CONSULTA, "MED-1", null, AHORA.plusDays(1),
                    EstadoCita.PROGRAMADA, "ok");
        }

        private final IGestionCitasAdminService real = new IGestionCitasAdminService() {
            @Override
            public ResultadoCita programarCita(String idUsuarioAdmin, DatosCrearCita datos) {
                return responder(error, () -> cita("CITA-9", datos.getIdPaciente()));
            }

            @Override
            public ResultadoCita reprogramarCita(String idUsuarioAdmin, String idCita, LocalDateTime nuevaFechaHora) {
                return responder(error, () -> cita(idCita, "PAC-1"));
            }

            @Override
            public ResultadoCita cancelarCita(String idUsuarioAdmin, String idCita) {
                return responder(error, () -> cita(idCita, "PAC-1"));
            }

            @Override
            public ResultadoCita consultarCita(String idUsuarioAdmin, String idCita) {
                return responder(error, () -> cita(idCita, "PAC-1"));
            }

            @Override
            public List<ResultadoCita> consultarHistorialPaciente(String idUsuarioAdmin, String idPaciente) {
                return responder(error, () -> List.of(cita("CITA-1", idPaciente), cita("CITA-2", idPaciente)));
            }
        };

        private IGestionCitasAdminService auditado() {
            return new GestionCitasAdminServiceAuditado(real, auditoria, citas);
        }

        @Test
        @DisplayName("CE: programar es CREAR; reprogramar y cancelar son MODIFICAR; consultar es CONSULTAR")
        void operacionesTrazadas() {
            // Ejecutar
            auditado().programarCita("ADMVO-1",
                    new DatosCrearCita("PAC-1", TipoCita.CONSULTA, "MED-1", null, AHORA.plusDays(1)));
            auditado().reprogramarCita("ADMVO-1", "CITA-9", AHORA.plusDays(2));
            auditado().cancelarCita("ADMVO-1", "CITA-9");
            auditado().consultarCita("ADMVO-1", "CITA-9");
            // Comprobar
            List<AccesoClinico> trazas = registro.obtenerTodas();
            assertAll(
                    () -> assertEquals(List.of(OperacionClinica.CREAR, OperacionClinica.MODIFICAR,
                            OperacionClinica.MODIFICAR, OperacionClinica.CONSULTAR),
                            trazas.stream().map(AccesoClinico::operacion).toList()),
                    () -> assertTrue(trazas.stream().allMatch(t -> "CU25".equals(t.casoDeUso())
                            && t.recurso() == TipoRecursoClinico.CITA && "PAC-1".equals(t.idPaciente())
                            && "CITA-9".equals(t.idRecurso()) && !t.denegado())));
        }

        @Test
        @DisplayName("CE: consultar el historial deja una traza por cada cita mostrada")
        void historialTrazaCadaCita() {
            // Ejecutar
            auditado().consultarHistorialPaciente("ADMVO-1", "PAC-3");
            // Comprobar
            List<AccesoClinico> trazas = registro.obtenerTodas();
            assertAll(
                    () -> assertEquals(List.of("CITA-1", "CITA-2"), trazas.stream().map(AccesoClinico::idRecurso).toList()),
                    () -> assertTrue(trazas.stream().allMatch(t -> "PAC-3".equals(t.idPaciente()))));
        }

        @Test
        @DisplayName("ERR: los accesos denegados se trazan con el paciente de la cita, de los datos o del historial")
        void denegados() {
            // Preparar
            citas.guardar(new Cita("CITA-5", "PAC-2", TipoCita.CONSULTA, "MED-1", null, AHORA.plusDays(3)));
            error = new SecurityException("No es administrativo");
            // Ejecutar
            assertThrows(SecurityException.class, () -> auditado().cancelarCita("MED-1", "CITA-5"));
            assertThrows(SecurityException.class, () -> auditado().programarCita("MED-1",
                    new DatosCrearCita("PAC-4", TipoCita.CONSULTA, "MED-1", null, AHORA.plusDays(1))));
            assertThrows(SecurityException.class, () -> auditado().consultarHistorialPaciente("MED-1", "PAC-6"));
            assertThrows(SecurityException.class, () -> auditado().consultarCita("MED-1", "CITA-99"));
            assertThrows(SecurityException.class, () -> auditado().programarCita("MED-1", null));
            // Comprobar
            List<AccesoClinico> trazas = registro.obtenerTodas();
            assertAll(
                    () -> assertTrue(trazas.stream().allMatch(AccesoClinico::denegado)),
                    () -> assertEquals(java.util.Arrays.asList("PAC-2", "PAC-4", "PAC-6", null, null),
                            trazas.stream().map(AccesoClinico::idPaciente).toList()));
        }

        @Test
        @DisplayName("ERR: los decoradores exigen el servicio, la auditoría y el repositorio")
        void dependenciasObligatorias() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new GestionCitasAdminServiceAuditado(null, auditoria, citas)),
                    () -> assertThrows(NullPointerException.class, () -> new GestionCitasAdminServiceAuditado(real, null, citas)),
                    () -> assertThrows(NullPointerException.class, () -> new GestionCitasAdminServiceAuditado(real, auditoria, null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new GestionSolicitudesServiceAuditado(null, auditoria, new SolicitudRepositoryEnMemoria())),
                    () -> assertThrows(NullPointerException.class, () -> new SolicitudPruebasServiceAuditado(null, auditoria)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudPruebasServiceAuditado(new SolicitudDePruebas().real, null)));
        }
    }

    @Nested
    @DisplayName("CU20 - Registro de realización de la prueba")
    class RegistroDeRealizacion {

        private RuntimeException error;
        private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();

        private static ResultadoRealizacion realizacion(String idCita) {
            return new ResultadoRealizacion(idCita, AHORA.minusDays(1), "SALA-RX-1", "RX-TORAX", "Radiografía de tórax",
                    "", false, EstadoCita.PROGRAMADA, EstadoSolicitud.CITADA, null);
        }

        private final IRegistroRealizacionService real = new IRegistroRealizacionService() {
            @Override
            public ResultadoRealizacion consultarCita(String idMedico, String idCita) {
                return responder(error, () -> realizacion(idCita));
            }

            @Override
            public ResultadoRealizacion registrarRealizacion(String idMedico, DatosRealizacion datos) {
                return responder(error, () -> realizacion(datos.idCita()));
            }
        };

        private IRegistroRealizacionService auditado() {
            return new RegistroRealizacionServiceAuditado(real, auditoria, citas);
        }

        @BeforeEach
        void citaDePrueba() {
            citas.guardar(new Cita("CITA-7", "PAC-3", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                    AHORA.minusDays(1)));
        }

        @Test
        @DisplayName("CE: abrir la cita es CONSULTAR y registrar la realización es MODIFICAR, con el paciente de la cita")
        void operacionesTrazadas() {
            // Ejecutar
            auditado().consultarCita("MED-1", "CITA-7");
            auditado().registrarRealizacion("MED-1",
                    new DatosRealizacion("CITA-7", AHORA.minusHours(20), "Sin incidencias", false, false));
            // Comprobar
            List<AccesoClinico> trazas = registro.obtenerTodas();
            assertAll(
                    () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.MODIFICAR),
                            trazas.stream().map(AccesoClinico::operacion).toList()),
                    () -> assertTrue(trazas.stream().allMatch(t -> "CU20".equals(t.casoDeUso())
                            && "MED-1".equals(t.idUsuario()) && "PAC-3".equals(t.idPaciente())
                            && t.recurso() == TipoRecursoClinico.CITA && "CITA-7".equals(t.idRecurso())
                            && !t.denegado())));
        }

        @Test
        @DisplayName("ERR: los accesos denegados se trazan con el paciente de la cita, si existe")
        void denegados() {
            // Preparar
            error = new SecurityException("No es médico");
            // Ejecutar
            assertThrows(SecurityException.class, () -> auditado().consultarCita("ADMVO-1", "CITA-7"));
            assertThrows(SecurityException.class, () -> auditado().registrarRealizacion("ADMVO-1", null));
            assertThrows(SecurityException.class, () -> auditado().consultarCita("ADMVO-1", "CITA-99"));
            // Comprobar
            List<AccesoClinico> trazas = registro.obtenerTodas();
            assertAll(
                    () -> assertTrue(trazas.stream().allMatch(AccesoClinico::denegado)),
                    () -> assertEquals(java.util.Arrays.asList("PAC-3", null, null),
                            trazas.stream().map(AccesoClinico::idPaciente).toList()));
        }

        @Test
        @DisplayName("ERR: los errores de datos o de estado no se trazan y las dependencias son obligatorias")
        void erroresNoSeTrazan() {
            // Preparar
            error = new IllegalStateException("La cita ya está realizada");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> auditado().consultarCita("MED-1", "CITA-7")),
                    () -> assertTrue(registro.obtenerTodas().isEmpty()),
                    () -> assertThrows(NullPointerException.class, () -> new RegistroRealizacionServiceAuditado(null, auditoria, citas)),
                    () -> assertThrows(NullPointerException.class, () -> new RegistroRealizacionServiceAuditado(real, null, citas)),
                    () -> assertThrows(NullPointerException.class, () -> new RegistroRealizacionServiceAuditado(real, auditoria, null)));
        }
    }
}
