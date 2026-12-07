package es.uclm.esi.iso2.servidor.medico.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPrueba;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests del CU21 (D-35). "Ahora" es el 30/11/2026 a las 10:00 según el reloj fijo del servidor. Los casos
 * siguen las clases de equivalencia (CE), los valores límite (VL) y la conjetura de errores (ERR).
 */
@DisplayName("CU21 - Registro de incidencias de la prueba")
class RegistroIncidenciasServiceTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 30, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String MEDICO = "MED-1";
    /** Médico autorizado que no pidió la prueba: también puede registrar incidencias (D-35, regla 1). */
    private static final String OTRO_MEDICO = "MED-2";
    private static final String MENSAJE_PERMISOS =
            "Solo un médico autorizado puede registrar y consultar incidencias de una prueba";

    private CitaRepositoryEnMemoria citas;
    private SolicitudRepositoryEnMemoria solicitudes;
    private IncidenciaRepositoryEnMemoria incidencias;
    private IRegistroIncidenciasService servicio;

    @BeforeEach
    void preparar() {
        citas = new CitaRepositoryEnMemoria();
        solicitudes = new SolicitudRepositoryEnMemoria();
        incidencias = new IncidenciaRepositoryEnMemoria();
        servicio = new RegistroIncidenciasServiceImpl(new ControlAccesoMedicoEnMemoria(Set.of(MEDICO, OTRO_MEDICO)),
                citas, solicitudes, CatalogoPruebasEnMemoria.conDatosDeEjemplo(), incidencias, RELOJ);
    }

    /**
     * Cita de prueba de PAC-1 con su solicitud de una ecografía abdominal pedida por MED-1. La solicitud está en
     * el estado coherente con la cita: realizada si la cita lo está, cancelada si la cita lo está y citada si no.
     */
    private String cita(String idCita, LocalDateTime fechaHora, EstadoCita estado) {
        EstadoSolicitud solicitud = switch (estado) {
            case REALIZADA -> EstadoSolicitud.REALIZADA;
            case CANCELADA -> EstadoSolicitud.CANCELADA;
            default -> EstadoSolicitud.CITADA;
        };
        return cita(idCita, fechaHora, estado, solicitud);
    }

    private String cita(String idCita, LocalDateTime fechaHora, EstadoCita estado, EstadoSolicitud estadoSolicitud) {
        String idSolicitud = "SOL-" + idCita;
        solicitudes.guardar(new SolicitudPruebaDiagnostica(idSolicitud, "PAC-1", MEDICO, "ECO-ABD", "Dolor",
                "Descartar litiasis", Prioridad.ORDINARIA, AHORA.minusDays(10), estadoSolicitud));
        citas.guardar(new Cita(idCita, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO-1", fechaHora, estado,
                idSolicitud));
        return idCita;
    }

    private String citaRealizada() {
        return cita("CITA-R", AHORA.minusHours(2), EstadoCita.REALIZADA);
    }

    private int envios;

    /** Identificador de envío distinto en cada llamada, como el que da el servidor al abrir la prueba. */
    private String clave() {
        return "ENVIO-" + ++envios;
    }

    private DatosIncidencia datos(String idCita) {
        return new DatosIncidencia(idCita, TipoIncidencia.TECNICA, GravedadIncidencia.LEVE, "El equipo se reinició", clave());
    }

    @Nested
    @DisplayName("Permisos (se comprueban lo primero)")
    class Permisos {

        @ParameterizedTest(name = "médico [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "ADMVO-1", "MED-NO-EXISTE"})
        @DisplayName("ERR: sin médico autorizado no se registra ni se consulta, aunque los datos también fallen")
        void sinPermiso(String idMedico) {
            // Ejecutar
            SecurityException registrar = assertThrows(SecurityException.class,
                    () -> servicio.registrarIncidencia(idMedico, null));
            SecurityException consultar = assertThrows(SecurityException.class,
                    () -> servicio.consultarPrueba(idMedico, "NO-EXISTE"));
            // Comprobar
            assertAll(
                    () -> assertEquals(MENSAJE_PERMISOS, registrar.getMessage()),
                    () -> assertEquals(MENSAJE_PERMISOS, consultar.getMessage()),
                    () -> assertTrue(incidencias.buscarPorCita("NO-EXISTE").isEmpty()));
        }

        @Test
        @DisplayName("CE: cualquier médico autorizado registra, aunque no pidiera la prueba, y queda como autor")
        void otroMedicoAutorizado() {
            // Preparar
            String idCita = citaRealizada();
            // Ejecutar
            ResultadoIncidencias resultado = servicio.registrarIncidencia("  " + OTRO_MEDICO + " ", datos(idCita));
            // Comprobar
            assertEquals(OTRO_MEDICO, resultado.incidencias().get(0).idMedico());
        }
    }

    @Nested
    @DisplayName("Datos de la incidencia")
    class Datos {

        @Test
        @DisplayName("ERR: sin datos")
        void sinDatos() {
            // Ejecutar
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> servicio.registrarIncidencia(MEDICO, null));
            // Comprobar
            assertEquals("Faltan los datos de la incidencia", error.getMessage());
        }

        @Test
        @DisplayName("ERR: sin tipo")
        void sinTipo() {
            // Ejecutar
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> servicio
                    .registrarIncidencia(MEDICO, new DatosIncidencia(citaRealizada(), null, GravedadIncidencia.GRAVE, "Algo", clave())));
            // Comprobar
            assertEquals("Indique el tipo de la incidencia", error.getMessage());
        }

        @Test
        @DisplayName("ERR: sin gravedad")
        void sinGravedad() {
            // Ejecutar
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> servicio
                    .registrarIncidencia(MEDICO, new DatosIncidencia(citaRealizada(), TipoIncidencia.CLINICA, null, "Algo", clave())));
            // Comprobar
            assertEquals("Indique la gravedad de la incidencia", error.getMessage());
        }

        @ParameterizedTest(name = "descripción [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\n\t"})
        @DisplayName("ERR: descripción vacía o solo con espacios")
        void sinDescripcion(String descripcion) {
            // Preparar
            String idCita = citaRealizada();
            // Ejecutar
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> servicio
                    .registrarIncidencia(MEDICO, new DatosIncidencia(idCita, TipoIncidencia.PACIENTE,
                            GravedadIncidencia.LEVE, descripcion, clave())));
            // Comprobar
            assertEquals("Describa la incidencia", error.getMessage());
        }

        @ParameterizedTest(name = "{0} caracteres (más 2 espacios en los extremos)")
        @ValueSource(ints = {1, 999, 1000})
        @DisplayName("VL: la descripción se admite hasta 1.000 caracteres sin contar los espacios de los extremos")
        void descripcionAdmitida(int longitud) {
            // Preparar
            String idCita = citaRealizada();
            String texto = "a".repeat(longitud);
            // Ejecutar
            ResultadoIncidencias resultado = servicio.registrarIncidencia(MEDICO, new DatosIncidencia(idCita,
                    TipoIncidencia.TECNICA, GravedadIncidencia.LEVE, " " + texto + " ", clave()));
            // Comprobar
            assertEquals(texto, resultado.incidencias().get(0).descripcion());
        }

        @Test
        @DisplayName("VL: 1.001 caracteres se rechazan")
        void descripcionLarga() {
            // Preparar
            String idCita = citaRealizada();
            // Ejecutar
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> servicio
                    .registrarIncidencia(MEDICO, new DatosIncidencia(idCita, TipoIncidencia.TECNICA,
                            GravedadIncidencia.LEVE, "a".repeat(IRegistroIncidenciasService.MAX_DESCRIPCION + 1), clave())));
            // Comprobar
            assertAll(
                    () -> assertEquals("La descripción no puede superar los 1000 caracteres", error.getMessage()),
                    () -> assertTrue(incidencias.buscarPorCita(idCita).isEmpty()));
        }

        @ParameterizedTest(name = "{0} / {1}")
        @CsvSource({"TECNICA, GRAVE", "CLINICA, MODERADA", "PACIENTE, LEVE", "CLINICA, CRITICA"})
        @DisplayName("CE: se guarda cada tipo y cada gravedad")
        void tiposYGravedades(TipoIncidencia tipo, GravedadIncidencia gravedad) {
            // Preparar
            String idCita = citaRealizada();
            // Ejecutar
            IncidenciaPrueba guardada = servicio.registrarIncidencia(MEDICO,
                    new DatosIncidencia(idCita, tipo, gravedad, "Incidencia", clave())).incidencias().get(0);
            // Comprobar
            assertAll(
                    () -> assertEquals(tipo, guardada.tipo()),
                    () -> assertEquals(gravedad, guardada.gravedad()));
        }
    }

    @Nested
    @DisplayName("Identificador de envío (doble clic)")
    class IdentificadorDeEnvio {

        @ParameterizedTest(name = "clave [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("ERR: sin identificador de envío no se registra")
        void sinClave(String claveEnvio) {
            // Preparar
            String idCita = citaRealizada();
            // Ejecutar
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> servicio
                    .registrarIncidencia(MEDICO, new DatosIncidencia(idCita, TipoIncidencia.TECNICA,
                            GravedadIncidencia.LEVE, "Algo", claveEnvio)));
            // Comprobar
            assertAll(
                    () -> assertEquals(RegistroIncidenciasServiceImpl.MENSAJE_SIN_CLAVE, error.getMessage()),
                    () -> assertTrue(incidencias.buscarPorCita(idCita).isEmpty()));
        }

        @Test
        @DisplayName("ERR: el mismo formulario enviado dos veces solo registra una incidencia")
        void dobleEnvio() {
            // Preparar
            String idCita = citaRealizada();
            DatosIncidencia datos = new DatosIncidencia(idCita, TipoIncidencia.TECNICA, GravedadIncidencia.LEVE,
                    "Algo", "ENVIO-UNICO");
            servicio.registrarIncidencia(MEDICO, datos);
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.registrarIncidencia(MEDICO, datos));
            // Comprobar
            assertAll(
                    () -> assertEquals(RegistroIncidenciasServiceImpl.MOTIVO_REENVIO, error.getMessage()),
                    () -> assertEquals(1, incidencias.buscarPorCita(idCita).size()));
        }

        @Test
        @DisplayName("CE: si la cita no admite la incidencia, el identificador no se gasta y sirve al reintentar")
        void claveNoGastada() {
            // Preparar
            String idCita = cita("CITA-G", AHORA.plusHours(1), EstadoCita.PROGRAMADA);
            DatosIncidencia datos = new DatosIncidencia(idCita, TipoIncidencia.PACIENTE, GravedadIncidencia.MODERADA,
                    "No se presenta", "ENVIO-REINTENTO");
            assertThrows(IllegalStateException.class, () -> servicio.registrarIncidencia(MEDICO, datos));
            citas.guardar(new Cita(idCita, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO-1",
                    AHORA.minusMinutes(1), EstadoCita.PROGRAMADA, "SOL-" + idCita));
            // Ejecutar
            ResultadoIncidencias resultado = servicio.registrarIncidencia(MEDICO, datos);
            // Comprobar
            assertEquals(1, resultado.incidencias().size());
        }

        @Test
        @DisplayName("ERR: si falla el guardado, el identificador se libera y el mismo formulario sirve al reintentar")
        void claveLiberadaSiFallaElGuardado() {
            // Preparar: un repositorio que falla al guardar la primera vez (doble hecho a mano)
            IncidenciaRepositoryEnMemoria fallaUnaVez = new IncidenciaRepositoryEnMemoria() {
                private boolean fallado;

                @Override
                public synchronized IncidenciaPrueba anadir(String idCita, String idMedico, LocalDateTime fecha,
                                                            TipoIncidencia tipo, GravedadIncidencia gravedad,
                                                            String descripcion) {
                    if (!fallado) {
                        fallado = true;
                        throw new IllegalStateException("Fallo al guardar");
                    }
                    return super.anadir(idCita, idMedico, fecha, tipo, gravedad, descripcion);
                }
            };
            IRegistroIncidenciasService conFallo = new RegistroIncidenciasServiceImpl(
                    new ControlAccesoMedicoEnMemoria(Set.of(MEDICO)), citas, solicitudes,
                    CatalogoPruebasEnMemoria.conDatosDeEjemplo(), fallaUnaVez, RELOJ);
            String idCita = citaRealizada();
            DatosIncidencia datos = new DatosIncidencia(idCita, TipoIncidencia.TECNICA, GravedadIncidencia.GRAVE,
                    "Se apaga el equipo", "ENVIO-FALLO");
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> conFallo.registrarIncidencia(MEDICO, datos));
            // Ejecutar
            ResultadoIncidencias resultado = conFallo.registrarIncidencia(MEDICO, datos);
            // Comprobar
            assertAll(
                    () -> assertEquals("Fallo al guardar", error.getMessage()),
                    () -> assertEquals(1, resultado.incidencias().size()),
                    () -> assertFalse(fallaUnaVez.reservarClaveEnvio("ENVIO-FALLO")));
        }

        @Test
        @DisplayName("CE: cada consulta y cada registro dan un identificador de envío nuevo")
        void claveNueva() {
            // Preparar
            String idCita = citaRealizada();
            // Ejecutar
            String primera = servicio.consultarPrueba(MEDICO, idCita).claveEnvio();
            String segunda = servicio.consultarPrueba(MEDICO, idCita).claveEnvio();
            String tras = servicio.registrarIncidencia(MEDICO, datos(idCita)).claveEnvio();
            // Comprobar
            assertAll(
                    () -> assertFalse(primera.isBlank()),
                    () -> assertEquals(3, java.util.Set.of(primera, segunda, tras).size()));
        }
    }

    @Nested
    @DisplayName("Cita de la prueba")
    class CitaDeLaPrueba {

        @ParameterizedTest(name = "cita [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {"  "})
        @DisplayName("ERR: sin cita, al registrar y al consultar")
        void sinCita(String idCita) {
            // Ejecutar
            IllegalArgumentException registrar = assertThrows(IllegalArgumentException.class,
                    () -> servicio.registrarIncidencia(MEDICO, datos(idCita)));
            IllegalArgumentException consultar = assertThrows(IllegalArgumentException.class,
                    () -> servicio.consultarPrueba(MEDICO, idCita));
            // Comprobar
            assertAll(
                    () -> assertEquals("Indique la cita de la prueba", registrar.getMessage()),
                    () -> assertEquals("Indique la cita de la prueba", consultar.getMessage()));
        }

        @Test
        @DisplayName("ERR: la cita no existe")
        void citaInexistente() {
            // Ejecutar
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> servicio.registrarIncidencia(MEDICO, datos("CITA-NO-EXISTE")));
            // Comprobar
            assertEquals("La incidencia tiene que estar asociada a una cita existente", error.getMessage());
        }

        @Test
        @DisplayName("ERR: la cita es una consulta, no una prueba diagnóstica")
        void noEsPrueba() {
            // Preparar
            citas.guardar(new Cita("CITA-C", "PAC-1", TipoCita.CONSULTA, "MED-1", null, AHORA.minusHours(1)));
            // Ejecutar
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> servicio.consultarPrueba(MEDICO, "CITA-C"));
            // Comprobar
            assertEquals("La cita no es de una prueba diagnóstica", error.getMessage());
        }

        @Test
        @DisplayName("ERR: la cita no tiene solicitud")
        void sinSolicitud() {
            // Preparar
            citas.guardar(new Cita("CITA-S", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                    AHORA.minusHours(1), EstadoCita.REALIZADA, "SOL-NO-EXISTE"));
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.consultarPrueba(MEDICO, "CITA-S"));
            // Comprobar
            assertEquals("La cita no está vinculada a una solicitud de prueba", error.getMessage());
        }

        @Test
        @DisplayName("ERR: la solicitud es de otro paciente")
        void solicitudDeOtroPaciente() {
            // Preparar
            String idCita = citaRealizada();
            citas.guardar(new Cita(idCita, "PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO-1",
                    AHORA.minusHours(2), EstadoCita.REALIZADA, "SOL-" + idCita));
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.registrarIncidencia(MEDICO, datos(idCita)));
            // Comprobar
            assertEquals("La solicitud vinculada a la cita es de otro paciente", error.getMessage());
        }

        @Test
        @DisplayName("ERR: el tipo de prueba de la solicitud no está en el catálogo")
        void tipoFueraDeCatalogo() {
            // Preparar
            solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-X", "PAC-1", MEDICO, "NO-EXISTE", "Dolor",
                    "Motivo", Prioridad.ORDINARIA, AHORA.minusDays(3), EstadoSolicitud.CITADA));
            citas.guardar(new Cita("CITA-X", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                    AHORA.minusHours(1), EstadoCita.REALIZADA, "SOL-X"));
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.consultarPrueba(MEDICO, "CITA-X"));
            // Comprobar
            assertEquals("El tipo de prueba de la solicitud no está en el catálogo", error.getMessage());
        }
    }

    @Nested
    @DisplayName("Cuándo admite incidencias (solo las ocurridas durante la prueba)")
    class Elegibilidad {

        @ParameterizedTest(name = "{0} a las {1} (ahora 10:00) → admite: {2}")
        @CsvSource({
                "REALIZADA,    2026-11-29T09:00, true",
                "REALIZADA,    2026-11-30T23:59, true",
                "REALIZADA,    2026-12-01T00:00, false",
                "PROGRAMADA,   2026-11-30T09:59, true",
                "PROGRAMADA,   2026-11-30T10:00, true",
                "PROGRAMADA,   2026-11-30T10:01, false",
                "REPROGRAMADA, 2026-11-29T16:00, true",
                "REPROGRAMADA, 2026-12-01T09:00, false",
                "CANCELADA,    2026-11-29T09:00, false"})
        @DisplayName("CE y VL: realizada, o programada con su hora ya alcanzada (la hora exacta cuenta)")
        void admite(EstadoCita estado, LocalDateTime fechaHora, boolean admite) {
            // Preparar
            String idCita = cita("CITA-E", fechaHora, estado);
            // Ejecutar
            ResultadoIncidencias consulta = servicio.consultarPrueba(MEDICO, idCita);
            // Comprobar
            assertAll(
                    () -> assertEquals(admite, consulta.puedeAnadirIncidencia()),
                    () -> assertEquals(admite, consulta.motivoNoAnadir() == null));
        }

        @ParameterizedTest(name = "cita {0} con solicitud {1} → admite: {2}")
        @CsvSource({
                "PROGRAMADA, PENDIENTE,  true",
                "PROGRAMADA, CITADA,     true",
                "PROGRAMADA, REALIZADA,  false",
                "PROGRAMADA, INFORMADA,  false",
                "PROGRAMADA, CANCELADA,  false",
                "REALIZADA,  REALIZADA,  true",
                "REALIZADA,  INFORMADA,  true",
                "REALIZADA,  PENDIENTE,  false",
                "REALIZADA,  CITADA,     false"})
        @DisplayName("CE: la cita y su solicitud tienen que ser coherentes, como en el CU20 (D-20)")
        void coherencia(EstadoCita estadoCita, EstadoSolicitud estadoSolicitud, boolean admite) {
            // Preparar
            String idCita = cita("CITA-H", AHORA.minusHours(1), estadoCita, estadoSolicitud);
            // Ejecutar
            ResultadoIncidencias consulta = servicio.consultarPrueba(MEDICO, idCita);
            // Comprobar
            assertAll(
                    () -> assertEquals(admite, consulta.puedeAnadirIncidencia()),
                    () -> assertEquals(admite ? null : RegistroIncidenciasServiceImpl.MOTIVO_INCOHERENTE + estadoSolicitud,
                            consulta.motivoNoAnadir()));
        }

        @Test
        @DisplayName("ERR: con la cita y la solicitud incoherentes no se registra la incidencia")
        void incoherenteNoRegistra() {
            // Preparar
            String idCita = cita("CITA-I", AHORA.minusHours(1), EstadoCita.REALIZADA, EstadoSolicitud.CITADA);
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.registrarIncidencia(MEDICO, datos(idCita)));
            // Comprobar
            assertAll(
                    () -> assertEquals("La cita y su solicitud no son coherentes: la solicitud está CITADA", error.getMessage()),
                    () -> assertTrue(incidencias.buscarPorCita(idCita).isEmpty()));
        }

        @Test
        @DisplayName("ERR: una cita cancelada se consulta, pero no admite incidencias")
        void cancelada() {
            // Preparar
            String idCita = cita("CITA-K", AHORA.minusDays(1), EstadoCita.CANCELADA);
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.registrarIncidencia(MEDICO, datos(idCita)));
            // Comprobar
            assertAll(
                    () -> assertEquals(RegistroIncidenciasServiceImpl.MOTIVO_CANCELADA, error.getMessage()),
                    () -> assertEquals(RegistroIncidenciasServiceImpl.MOTIVO_CANCELADA,
                            servicio.consultarPrueba(MEDICO, idCita).motivoNoAnadir()),
                    () -> assertTrue(incidencias.buscarPorCita(idCita).isEmpty()));
        }

        @Test
        @DisplayName("VL: una prueba que empieza dentro de un minuto todavía no admite incidencias")
        void futura() {
            // Preparar
            String idCita = cita("CITA-F", AHORA.plusMinutes(1), EstadoCita.PROGRAMADA);
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.registrarIncidencia(MEDICO, datos(idCita)));
            // Comprobar
            assertEquals(RegistroIncidenciasServiceImpl.MOTIVO_NO_EMPEZADA, error.getMessage());
        }
    }

    @Nested
    @DisplayName("Registro y consulta")
    class RegistroYConsulta {

        @Test
        @DisplayName("CE: la fecha de registro es la del reloj del servidor y la incidencia queda asociada a la cita")
        void registra() {
            // Preparar
            String idCita = citaRealizada();
            // Ejecutar
            ResultadoIncidencias resultado = servicio.registrarIncidencia(MEDICO, datos(idCita));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(new IncidenciaPrueba("INC-1", idCita, MEDICO, AHORA, TipoIncidencia.TECNICA,
                            GravedadIncidencia.LEVE, "El equipo se reinició")), resultado.incidencias()),
                    () -> assertEquals(resultado.incidencias(), incidencias.buscarPorCita(idCita)),
                    () -> assertEquals("INC-1", resultado.idIncidenciaRegistrada()));
        }

        @Test
        @DisplayName("CE: la consulta devuelve los datos de la prueba sin datos personales del paciente")
        void datosDeLaPrueba() {
            // Preparar
            String idCita = cita("CITA-D", AHORA.minusHours(3), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoIncidencias consulta = servicio.consultarPrueba(MEDICO, " " + idCita + " ");
            // Comprobar
            assertEquals(new ResultadoIncidencias(idCita, "SOL-" + idCita, AHORA.minusHours(3), "SALA-ECO-1", "ECO-ABD",
                    "Ecografía abdominal", EstadoCita.PROGRAMADA, true, null, List.of(), null, consulta.claveEnvio()),
                    consulta);
        }

        @Test
        @DisplayName("CE: varias incidencias, también iguales, de la más reciente a la más antigua; a igual hora, la última primero")
        void orden() {
            // Preparar
            String idCita = citaRealizada();
            incidencias.anadir(idCita, MEDICO, AHORA.minusMinutes(30), TipoIncidencia.CLINICA, GravedadIncidencia.GRAVE, "Antigua");
            incidencias.anadir(idCita, MEDICO, AHORA, TipoIncidencia.TECNICA, GravedadIncidencia.LEVE, "Igual");
            // Ejecutar
            servicio.registrarIncidencia(MEDICO, datos(idCita));
            servicio.registrarIncidencia(MEDICO, datos(idCita));
            List<IncidenciaPrueba> lista = servicio.consultarPrueba(MEDICO, idCita).incidencias();
            // Comprobar
            assertEquals(List.of("INC-4", "INC-3", "INC-2", "INC-1"),
                    lista.stream().map(IncidenciaPrueba::idIncidencia).toList());
        }

        @ParameterizedTest(name = "estado {0}")
        @EnumSource(EstadoCita.class)
        @DisplayName("CE: se pueden consultar las incidencias de una cita futura en cualquier estado, aunque no admita nuevas")
        void consultaEnCualquierEstado(EstadoCita estado) {
            // Preparar
            String idCita = cita("CITA-Q", AHORA.plusDays(2), estado);
            // Ejecutar
            ResultadoIncidencias consulta = servicio.consultarPrueba(MEDICO, idCita);
            // Comprobar
            assertAll(
                    () -> assertEquals(estado, consulta.estadoCita()),
                    () -> assertFalse(consulta.puedeAnadirIncidencia()));
        }

        @Test
        @DisplayName("ERR: una cita realizada cuyo día no ha llegado es incoherente y no admite incidencias")
        void realizadaFutura() {
            // Preparar
            String idCita = cita("CITA-RF", AHORA.plusDays(1), EstadoCita.REALIZADA);
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.registrarIncidencia(MEDICO, datos(idCita)));
            // Comprobar
            assertAll(
                    () -> assertEquals(RegistroIncidenciasServiceImpl.MOTIVO_REALIZADA_FUTURA, error.getMessage()),
                    () -> assertTrue(incidencias.buscarPorCita(idCita).isEmpty()));
        }

        @Test
        @DisplayName("ERR: el resultado copia la lista: no se puede modificar desde fuera")
        void resultadoInmutable() {
            // Preparar
            ResultadoIncidencias resultado = new ResultadoIncidencias("C", "S", AHORA, "SALA", "ECO-ABD", "Eco",
                    EstadoCita.REALIZADA, false, "motivo", null, null, "K-X");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(resultado.incidencias().isEmpty()),
                    () -> assertThrows(UnsupportedOperationException.class, () -> resultado.incidencias().clear()),
                    () -> assertFalse(resultado.puedeAnadirIncidencia()),
                    () -> assertNull(new ResultadoIncidencias("C", "S", AHORA, "SALA", "ECO-ABD", "Eco",
                            EstadoCita.REALIZADA, true, null, List.of(), null, "K-X").motivoNoAnadir()));
        }
    }

    @Test
    @DisplayName("ERR: el servicio no admite dependencias nulas")
    void dependenciasObligatorias() {
        // Ejecutar y comprobar
        assertThrows(NullPointerException.class, () -> new RegistroIncidenciasServiceImpl(null, citas, solicitudes,
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), incidencias, RELOJ));
    }

}
