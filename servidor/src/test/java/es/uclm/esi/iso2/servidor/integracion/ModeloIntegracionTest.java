package es.uclm.esi.iso2.servidor.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.actividad.CategoriaEvento;
import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;

@DisplayName("CU36 - Modelo de la integración con los sistemas hospitalarios")
class ModeloIntegracionTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static ConexionSistema conexion(SistemaHospitalario sistema, boolean activa) {
        return new ConexionSistema(sistema, "https://sistema.hospital.es", sistema.estandares().iterator().next(),
                activa, 10);
    }

    @Nested
    @DisplayName("Sistemas y estándares")
    class SistemasYEstandares {

        @Test
        @DisplayName("Los cuatro sistemas del criterio de aceptación tienen nombre y al menos un estándar")
        void cuatroSistemas() {
            assertAll(
                    () -> assertEquals(List.of("SSO", "HCE", "ADMISION", "RIS_PACS"),
                            Arrays.stream(SistemaHospitalario.values()).map(Enum::name).toList()),
                    () -> assertTrue(Arrays.stream(SistemaHospitalario.values())
                            .allMatch(s -> !s.nombre().isBlank() && !s.estandares().isEmpty())),
                    () -> assertTrue(Arrays.stream(EstandarIntercambio.values()).allMatch(e -> !e.descripcion().isBlank())),
                    () -> assertTrue(Arrays.stream(EstadoConexion.values()).allMatch(e -> !e.descripcion().isBlank())));
        }

        @Test
        @DisplayName("DICOM, HL7 y FHIR los usa algún sistema de información médica; null no lo admite ninguno")
        void estandaresMedicos() {
            assertAll(
                    () -> assertTrue(SistemaHospitalario.RIS_PACS.admite(EstandarIntercambio.DICOM)),
                    () -> assertTrue(SistemaHospitalario.HCE.admite(EstandarIntercambio.HL7)),
                    () -> assertTrue(SistemaHospitalario.HCE.admite(EstandarIntercambio.FHIR)),
                    () -> assertFalse(SistemaHospitalario.SSO.admite(null)),
                    () -> assertThrows(UnsupportedOperationException.class,
                            () -> SistemaHospitalario.HCE.estandares().add(EstandarIntercambio.DICOM)));
        }

        @Test
        @DisplayName("ERR: una conexión exige sistema, dirección y estándar; una alerta, id, fecha y sistema")
        void camposObligatorios() {
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConexionSistema(null, "https://a.es", EstandarIntercambio.HL7, true, 10)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConexionSistema(SistemaHospitalario.HCE, null, EstandarIntercambio.HL7, true, 10)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConexionSistema(SistemaHospitalario.HCE, "https://a.es", null, true, 10)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new AlertaIntegracion(null, AHORA, SistemaHospitalario.HCE, "x")),
                    () -> assertThrows(NullPointerException.class,
                            () -> new AlertaIntegracion("A", null, SistemaHospitalario.HCE, "x")),
                    () -> assertThrows(NullPointerException.class, () -> new AlertaIntegracion("A", AHORA, null, "x")),
                    () -> assertEquals("", new AlertaIntegracion("A", AHORA, SistemaHospitalario.HCE, null).mensaje()));
        }
    }

    @Nested
    @DisplayName("Repositorio de conexiones")
    class Repositorio {

        @Test
        @DisplayName("Una conexión por sistema, en el orden de los sistemas; la lista no se puede modificar")
        void unaPorSistema() {
            // Preparar
            ConexionesRepositoryEnMemoria repositorio = new ConexionesRepositoryEnMemoria();
            // Ejecutar
            repositorio.guardar(conexion(SistemaHospitalario.RIS_PACS, true));
            repositorio.guardar(conexion(SistemaHospitalario.HCE, true));
            repositorio.guardar(conexion(SistemaHospitalario.HCE, false));
            // Comprobar
            List<ConexionSistema> todas = repositorio.listar();
            assertAll(
                    () -> assertEquals(List.of(SistemaHospitalario.HCE, SistemaHospitalario.RIS_PACS),
                            todas.stream().map(ConexionSistema::sistema).toList()),
                    () -> assertFalse(repositorio.buscar(SistemaHospitalario.HCE).orElseThrow().activa()),
                    () -> assertTrue(repositorio.buscar(SistemaHospitalario.SSO).isEmpty()),
                    () -> assertTrue(repositorio.buscar(null).isEmpty()),
                    () -> assertThrows(UnsupportedOperationException.class, () -> todas.clear()),
                    () -> assertThrows(NullPointerException.class, () -> repositorio.guardar(null)));
        }
    }

    @Nested
    @DisplayName("Sistemas simulados")
    class Simulados {

        @Test
        @DisplayName("Todos responden salvo los marcados como caídos, que vuelven a responder al reactivarlos")
        void caidos() {
            // Preparar
            SistemasHospitalariosSimulados sistemas = new SistemasHospitalariosSimulados();
            ConexionSistema hce = conexion(SistemaHospitalario.HCE, true);
            // Ejecutar y comprobar
            assertTrue(sistemas.responde(hce));
            sistemas.setDisponible(SistemaHospitalario.HCE, false);
            assertAll(
                    () -> assertFalse(sistemas.responde(hce)),
                    () -> assertTrue(sistemas.responde(conexion(SistemaHospitalario.SSO, true))),
                    () -> assertFalse(sistemas.responde(null)),
                    () -> assertThrows(NullPointerException.class, () -> sistemas.setDisponible(null, true)));
            sistemas.setDisponible(SistemaHospitalario.HCE, true);
            assertTrue(sistemas.responde(hce));
        }
    }

    @Nested
    @DisplayName("Monitor de las integraciones")
    class Monitor {

        private EventoSistemaRepositoryEnMemoria eventos;
        private MonitorIntegraciones monitor;

        @BeforeEach
        void preparar() {
            eventos = new EventoSistemaRepositoryEnMemoria();
            monitor = new MonitorIntegraciones(new RegistroActividad(eventos, RELOJ), RELOJ);
        }

        @Test
        @DisplayName("Un fallo crea la alerta con la hora del reloj y un evento FALLO_INTEGRACION de categoría INTEGRACION")
        void registraFallo() {
            // Ejecutar
            AlertaIntegracion alerta = monitor.registrarFallo(SistemaHospitalario.HCE, "ADMIN-1", "  no responde  ");
            // Comprobar
            EventoSistema evento = eventos.obtenerTodos().get(0);
            assertAll(
                    () -> assertEquals("ALR-1", alerta.id()),
                    () -> assertEquals(AHORA, alerta.fechaHora()),
                    () -> assertEquals("No se puede conectar con Historia Clínica Electrónica (HCE): no responde",
                            alerta.mensaje()),
                    () -> assertEquals(Optional.of(EstadoConexion.SIN_CONEXION),
                            monitor.ultimoResultado(SistemaHospitalario.HCE)),
                    () -> assertEquals(TipoEventoSistema.FALLO_INTEGRACION, evento.tipo()),
                    () -> assertEquals(CategoriaEvento.INTEGRACION, evento.categoria()),
                    () -> assertEquals(ResultadoEvento.FALLIDO, evento.resultado()),
                    () -> assertEquals("CU36", evento.casoDeUso()),
                    () -> assertEquals(alerta.mensaje(), evento.detalle()));
        }

        @Test
        @DisplayName("Sin detalle, el mensaje solo dice el sistema")
        void falloSinDetalle() {
            assertAll(
                    () -> assertEquals("No se puede conectar con Admisión",
                            monitor.registrarFallo(SistemaHospitalario.ADMISION, null, null).mensaje()),
                    () -> assertEquals("No se puede conectar con Admisión",
                            monitor.registrarFallo(SistemaHospitalario.ADMISION, null, "  ").mensaje()),
                    () -> assertThrows(NullPointerException.class, () -> monitor.registrarFallo(null, null, "x")));
        }

        @Test
        @DisplayName("Conectar, fallar y olvidar cambian el último resultado; las alertas no se pueden modificar")
        void ultimoResultado() {
            // Ejecutar y comprobar
            assertTrue(monitor.ultimoResultado(SistemaHospitalario.SSO).isEmpty());
            monitor.registrarConexion(SistemaHospitalario.SSO);
            assertEquals(Optional.of(EstadoConexion.CONECTADA), monitor.ultimoResultado(SistemaHospitalario.SSO));
            monitor.olvidarResultado(SistemaHospitalario.SSO);
            assertAll(
                    () -> assertTrue(monitor.ultimoResultado(SistemaHospitalario.SSO).isEmpty()),
                    () -> assertThrows(UnsupportedOperationException.class, () -> monitor.alertas().clear()),
                    () -> assertThrows(NullPointerException.class, () -> monitor.registrarConexion(null)));
        }

        @Test
        @DisplayName("ERR: el monitor exige registro y reloj")
        void dependenciasObligatorias() {
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new MonitorIntegraciones(null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new MonitorIntegraciones(new RegistroActividad(eventos, RELOJ), null)));
        }
    }
}
