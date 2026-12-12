package es.uclm.esi.iso2.servidor.administrador.integraciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.IEventoSistemaRepository;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ControlAccesoAdministradorEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.AlertaIntegracion;
import es.uclm.esi.iso2.servidor.integracion.ConexionesRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.EstadoConexion;
import es.uclm.esi.iso2.servidor.integracion.EstandarIntercambio;
import es.uclm.esi.iso2.servidor.integracion.IConexionesRepository;
import es.uclm.esi.iso2.servidor.integracion.MonitorIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;
import es.uclm.esi.iso2.servidor.integracion.SistemasHospitalariosSimulados;

@DisplayName("CU36 - Gestión de la integración con los sistemas hospitalarios")
class IntegracionesServiceTest {

    private static final String ADMIN = "ADMIN-1";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String URL_HCE = "https://hce.hospital.es/fhir";

    private IEventoSistemaRepository eventos;
    private IConexionesRepository conexiones;
    private SistemasHospitalariosSimulados sistemas;
    private IIntegracionesService servicio;

    @BeforeEach
    void preparar() {
        eventos = new EventoSistemaRepositoryEnMemoria();
        RegistroActividad registro = new RegistroActividad(eventos, RELOJ);
        conexiones = new ConexionesRepositoryEnMemoria();
        sistemas = new SistemasHospitalariosSimulados();
        servicio = new IntegracionesServiceImpl(new ControlAccesoAdministradorEnMemoria(Set.of(ADMIN)), conexiones,
                sistemas, new MonitorIntegraciones(registro, RELOJ), registro);
    }

    private static DatosConexion hce(String direccion, EstandarIntercambio estandar, boolean activa, int tiempo) {
        return new DatosConexion(SistemaHospitalario.HCE, direccion, estandar, activa, tiempo);
    }

    private static DatosConexion hceValida() {
        return hce(URL_HCE, EstandarIntercambio.FHIR, true, 10);
    }

    private static EstadoIntegracion de(ResultadoIntegraciones resultado, SistemaHospitalario sistema) {
        return resultado.sistemas().stream().filter(s -> s.sistema() == sistema).findFirst().orElseThrow();
    }

    /** Eventos que ha dejado el CU36 en la auditoría del sistema (CU34). */
    private List<EventoSistema> eventosCu36() {
        return eventos.obtenerTodos().stream().filter(e -> "CU36".equals(e.casoDeUso())).toList();
    }

    @Nested
    @DisplayName("CA4: solo el administrador gestiona las conexiones")
    class Permisos {

        @ParameterizedTest(name = "usuario \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "MED-1", "admin-1"})
        @DisplayName("ERR: un usuario que no es administrador, vacío o nulo recibe SecurityException en las tres operaciones")
        void noAdministrador(String usuario) {
            assertAll(
                    () -> assertEquals(IntegracionesServiceImpl.ACCESO_DENEGADO, assertThrows(SecurityException.class,
                            () -> servicio.consultarIntegraciones(usuario)).getMessage()),
                    () -> assertThrows(SecurityException.class, () -> servicio.guardarConexion(usuario, hceValida())),
                    () -> assertThrows(SecurityException.class, () -> servicio.comprobarConexiones(usuario)),
                    () -> assertTrue(conexiones.listar().isEmpty()));
        }

        @Test
        @DisplayName("Los permisos se comprueban antes que los datos")
        void permisosAntesQueDatos() {
            assertThrows(SecurityException.class, () -> servicio.guardarConexion("MED-1", null));
        }

        @Test
        @DisplayName("ERR: el intento de cambiar una conexión sin permisos queda en la auditoría como DENEGADO")
        void intentoDenegadoRegistrado() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> servicio.guardarConexion("MED-1", hceValida()));
            // Comprobar
            EventoSistema evento = eventosCu36().get(0);
            assertAll(
                    () -> assertEquals(1, eventosCu36().size()),
                    () -> assertEquals("MED-1", evento.idUsuario()),
                    () -> assertEquals(TipoEventoSistema.CAMBIO_CONFIGURACION, evento.tipo()),
                    () -> assertEquals(ResultadoEvento.DENEGADO, evento.resultado()));
        }

        @Test
        @DisplayName("El administrador con espacios alrededor también entra")
        void administradorConEspacios() {
            assertEquals(4, servicio.consultarIntegraciones(" " + ADMIN + " ").sistemas().size());
        }
    }

    @Nested
    @DisplayName("CA1: el administrador configura la conexión con cada sistema")
    class Configuracion {

        @Test
        @DisplayName("Sin configurar: salen los cuatro sistemas, en orden, sin conexión ni alertas")
        void sinConfigurar() {
            // Ejecutar
            ResultadoIntegraciones resultado = servicio.consultarIntegraciones(ADMIN);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(SistemaHospitalario.values()),
                            resultado.sistemas().stream().map(EstadoIntegracion::sistema).toList()),
                    () -> assertTrue(resultado.sistemas().stream()
                            .allMatch(s -> s.conexion() == null && s.estado() == EstadoConexion.SIN_CONFIGURAR)),
                    () -> assertTrue(resultado.alertas().isEmpty()),
                    () -> assertNull(resultado.aviso()));
        }

        @Test
        @DisplayName("Guarda la conexión, queda «sin comprobar» y el cambio se registra en la auditoría")
        void guardaConexion() {
            // Ejecutar
            ResultadoIntegraciones resultado = servicio.guardarConexion(ADMIN, hce("  " + URL_HCE + "  ",
                    EstandarIntercambio.FHIR, true, 10));
            // Comprobar
            EstadoIntegracion hce = de(resultado, SistemaHospitalario.HCE);
            EventoSistema evento = eventosCu36().get(0);
            assertAll(
                    () -> assertEquals(URL_HCE, hce.conexion().direccion()),
                    () -> assertEquals(EstandarIntercambio.FHIR, hce.conexion().estandar()),
                    () -> assertEquals(10, hce.conexion().tiempoEsperaSegundos()),
                    () -> assertEquals(EstadoConexion.SIN_COMPROBAR, hce.estado()),
                    () -> assertTrue(resultado.aviso().startsWith("Conexión con Historia Clínica Electrónica (HCE) guardada")),
                    () -> assertEquals(ADMIN, evento.idUsuario()),
                    () -> assertEquals(TipoEventoSistema.CAMBIO_CONFIGURACION, evento.tipo()),
                    () -> assertEquals(ResultadoEvento.CORRECTO, evento.resultado()));
        }

        @Test
        @DisplayName("Una conexión desactivada se guarda como «desactivada»")
        void desactivada() {
            ResultadoIntegraciones resultado = servicio.guardarConexion(ADMIN, hce(URL_HCE, EstandarIntercambio.HL7, false, 10));
            assertEquals(EstadoConexion.DESACTIVADA, de(resultado, SistemaHospitalario.HCE).estado());
        }

        @Test
        @DisplayName("Guardar otra vez el mismo sistema sustituye la conexión y olvida el último resultado")
        void sustituye() {
            // Preparar: la HCE se comprueba y responde
            servicio.guardarConexion(ADMIN, hceValida());
            servicio.comprobarConexiones(ADMIN);
            // Ejecutar
            ResultadoIntegraciones resultado = servicio.guardarConexion(ADMIN,
                    hce("https://otra-hce.hospital.es/hl7", EstandarIntercambio.HL7, true, 30));
            // Comprobar
            EstadoIntegracion hce = de(resultado, SistemaHospitalario.HCE);
            assertAll(
                    () -> assertEquals(1, conexiones.listar().size()),
                    () -> assertEquals("https://otra-hce.hospital.es/hl7", hce.conexion().direccion()),
                    () -> assertEquals(EstadoConexion.SIN_COMPROBAR, hce.estado()));
        }
    }

    @Nested
    @DisplayName("CA2: estándares de intercambio de cada sistema")
    class Estandares {

        @ParameterizedTest(name = "{0} admite {1}")
        @CsvSource({"SSO, SAML", "SSO, OPENID_CONNECT", "HCE, HL7", "HCE, FHIR", "ADMISION, HL7", "ADMISION, FHIR",
                "RIS_PACS, DICOM", "RIS_PACS, HL7"})
        @DisplayName("CE: cada sistema acepta sus estándares")
        void admitidos(SistemaHospitalario sistema, EstandarIntercambio estandar) {
            ResultadoIntegraciones resultado = servicio.guardarConexion(ADMIN,
                    new DatosConexion(sistema, "https://sistema.hospital.es", estandar, true, 10));
            assertEquals(estandar, de(resultado, sistema).conexion().estandar());
        }

        @ParameterizedTest(name = "{0} no admite {1}")
        @CsvSource({"SSO, HL7", "HCE, DICOM", "HCE, SAML", "ADMISION, DICOM", "RIS_PACS, FHIR", "RIS_PACS, OPENID_CONNECT"})
        @DisplayName("ERR: un estándar que no es del sistema se rechaza y no se guarda nada")
        void noAdmitidos(SistemaHospitalario sistema, EstandarIntercambio estandar) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> servicio.guardarConexion(
                    ADMIN, new DatosConexion(sistema, "https://sistema.hospital.es", estandar, true, 10)));
            assertAll(
                    () -> assertTrue(ex.getMessage().contains("solo admite estos estándares")),
                    () -> assertTrue(conexiones.listar().isEmpty()));
        }

        @Test
        @DisplayName("El mensaje dice qué estándares admite el sistema")
        void mensajeConLosAdmitidos() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> servicio.guardarConexion(ADMIN, hce(URL_HCE, EstandarIntercambio.DICOM, true, 10)));
            assertEquals("Historia Clínica Electrónica (HCE) solo admite estos estándares: HL7, FHIR.", ex.getMessage());
        }
    }

    @Nested
    @DisplayName("Validación de la configuración")
    class Validacion {

        @Test
        @DisplayName("ERR: sin datos o sin sistema")
        void sinDatosNiSistema() {
            assertAll(
                    () -> assertEquals("Faltan los datos de la conexión.", assertThrows(IllegalArgumentException.class,
                            () -> servicio.guardarConexion(ADMIN, null)).getMessage()),
                    () -> assertEquals("El campo 'sistema' es obligatorio.", assertThrows(IllegalArgumentException.class,
                            () -> servicio.guardarConexion(ADMIN, new DatosConexion(null, URL_HCE,
                                    EstandarIntercambio.FHIR, true, 10))).getMessage()),
                    () -> assertEquals("El campo 'estándar' es obligatorio.", assertThrows(IllegalArgumentException.class,
                            () -> servicio.guardarConexion(ADMIN, hce(URL_HCE, null, true, 10))).getMessage()));
        }

        @ParameterizedTest(name = "dirección \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("ERR: la dirección es obligatoria")
        void direccionVacia(String direccion) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> servicio.guardarConexion(ADMIN, hce(direccion, EstandarIntercambio.FHIR, true, 10)));
            assertEquals("El campo 'dirección' es obligatorio.", ex.getMessage());
        }

        @ParameterizedTest(name = "dirección \"{0}\"")
        @ValueSource(strings = {"http://hce.hospital.es/fhir", "ftp://hce.hospital.es", "hce.hospital.es/fhir",
                "https://", "https:///fhir", "https://usuario:clave@hce.hospital.es/fhir", "https://hce hospital.es"})
        @DisplayName("ERR: la dirección tiene que ser una URL https completa y sin credenciales")
        void direccionNoValida(String direccion) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> servicio.guardarConexion(ADMIN, hce(direccion, EstandarIntercambio.FHIR, true, 10)));
            assertTrue(ex.getMessage().startsWith("La dirección debe ser una URL https completa"));
        }

        @Test
        @DisplayName("CE: el esquema HTTPS en mayúsculas también vale")
        void esquemaEnMayusculas() {
            ResultadoIntegraciones resultado = servicio.guardarConexion(ADMIN,
                    hce("HTTPS://hce.hospital.es/fhir", EstandarIntercambio.FHIR, true, 10));
            assertEquals("HTTPS://hce.hospital.es/fhir", de(resultado, SistemaHospitalario.HCE).conexion().direccion());
        }

        @Test
        @DisplayName("VL: la dirección admite hasta 200 caracteres")
        void longitudDireccion() {
            String base = "https://hce.hospital.es/";
            String justo = base + "a".repeat(IntegracionesServiceImpl.MAX_DIRECCION - base.length());
            String unoMas = justo + "a";
            assertAll(
                    () -> assertEquals(justo, de(servicio.guardarConexion(ADMIN,
                            hce(justo, EstandarIntercambio.FHIR, true, 10)), SistemaHospitalario.HCE).conexion().direccion()),
                    () -> assertEquals("La dirección no puede tener más de 200 caracteres.",
                            assertThrows(IllegalArgumentException.class, () -> servicio.guardarConexion(ADMIN,
                                    hce(unoMas, EstandarIntercambio.FHIR, true, 10))).getMessage()));
        }

        @ParameterizedTest(name = "{0} s")
        @ValueSource(ints = {1, 2, 59, 60})
        @DisplayName("VL: el tiempo de espera admite de 1 a 60 segundos")
        void tiempoValido(int segundos) {
            ResultadoIntegraciones resultado = servicio.guardarConexion(ADMIN, hce(URL_HCE, EstandarIntercambio.FHIR, true, segundos));
            assertEquals(segundos, de(resultado, SistemaHospitalario.HCE).conexion().tiempoEsperaSegundos());
        }

        @ParameterizedTest(name = "{0} s")
        @ValueSource(ints = {-1, 0, 61})
        @DisplayName("VL: un tiempo de espera fuera de 1 a 60 segundos se rechaza")
        void tiempoNoValido(int segundos) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> servicio.guardarConexion(ADMIN, hce(URL_HCE, EstandarIntercambio.FHIR, true, segundos)));
            assertEquals("El tiempo de espera debe estar entre 1 y 60 segundos.", ex.getMessage());
        }

        @Test
        @DisplayName("ERR: una configuración no válida no se guarda y queda en la auditoría como FALLIDO")
        void noValidaRegistrada() {
            // Ejecutar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.guardarConexion(ADMIN, hce(URL_HCE, EstandarIntercambio.FHIR, true, 0)));
            // Comprobar
            EventoSistema evento = eventosCu36().get(0);
            assertAll(
                    () -> assertTrue(conexiones.listar().isEmpty()),
                    () -> assertEquals(ResultadoEvento.FALLIDO, evento.resultado()),
                    () -> assertTrue(evento.detalle().startsWith("Configuración no válida")));
        }
    }

    @Nested
    @DisplayName("CA3: si se pierde la conexión, se registra el fallo y se avisa")
    class Comprobacion {

        @Test
        @DisplayName("Sin conexiones activas no se comprueba nada")
        void sinActivas() {
            // Preparar
            servicio.guardarConexion(ADMIN, hce(URL_HCE, EstandarIntercambio.FHIR, false, 10));
            // Ejecutar
            ResultadoIntegraciones resultado = servicio.comprobarConexiones(ADMIN);
            // Comprobar
            assertAll(
                    () -> assertEquals("No hay ninguna conexión activa que comprobar.", resultado.aviso()),
                    () -> assertEquals(EstadoConexion.DESACTIVADA, de(resultado, SistemaHospitalario.HCE).estado()));
        }

        @Test
        @DisplayName("Los sistemas que responden quedan «conectados», sin alertas")
        void todosResponden() {
            // Preparar
            servicio.guardarConexion(ADMIN, hceValida());
            servicio.guardarConexion(ADMIN, new DatosConexion(SistemaHospitalario.RIS_PACS,
                    "https://pacs.hospital.es/dicomweb", EstandarIntercambio.DICOM, true, 10));
            // Ejecutar
            ResultadoIntegraciones resultado = servicio.comprobarConexiones(ADMIN);
            // Comprobar
            assertAll(
                    () -> assertEquals("Comprobadas 2 conexiones: todos los sistemas responden.", resultado.aviso()),
                    () -> assertEquals(EstadoConexion.CONECTADA, de(resultado, SistemaHospitalario.HCE).estado()),
                    () -> assertEquals(EstadoConexion.CONECTADA, de(resultado, SistemaHospitalario.RIS_PACS).estado()),
                    () -> assertEquals(EstadoConexion.SIN_CONFIGURAR, de(resultado, SistemaHospitalario.SSO).estado()),
                    () -> assertTrue(resultado.alertas().isEmpty()));
        }

        @Test
        @DisplayName("Un sistema que no responde queda «sin conexión», con alerta y con el fallo en la auditoría")
        void sistemaCaido() {
            // Preparar
            servicio.guardarConexion(ADMIN, hceValida());
            sistemas.setDisponible(SistemaHospitalario.HCE, false);
            // Ejecutar
            ResultadoIntegraciones resultado = servicio.comprobarConexiones(ADMIN);
            // Comprobar
            AlertaIntegracion alerta = resultado.alertas().get(0);
            EventoSistema fallo = eventosCu36().stream()
                    .filter(e -> e.tipo() == TipoEventoSistema.FALLO_INTEGRACION).findFirst().orElseThrow();
            assertAll(
                    () -> assertEquals(EstadoConexion.SIN_CONEXION, de(resultado, SistemaHospitalario.HCE).estado()),
                    () -> assertTrue(resultado.aviso().contains("Sin conexión: Historia Clínica Electrónica (HCE)")),
                    () -> assertEquals(SistemaHospitalario.HCE, alerta.sistema()),
                    () -> assertEquals(AHORA, alerta.fechaHora()),
                    () -> assertTrue(alerta.mensaje().contains("no responde en 10 s")),
                    () -> assertEquals(ResultadoEvento.FALLIDO, fallo.resultado()),
                    () -> assertEquals(ADMIN, fallo.idUsuario()));
        }

        @Test
        @DisplayName("Cuando el sistema vuelve a responder pasa a «conectada», pero la alerta anterior se conserva")
        void vuelveAResponder() {
            // Preparar
            servicio.guardarConexion(ADMIN, hceValida());
            sistemas.setDisponible(SistemaHospitalario.HCE, false);
            servicio.comprobarConexiones(ADMIN);
            sistemas.setDisponible(SistemaHospitalario.HCE, true);
            // Ejecutar
            ResultadoIntegraciones resultado = servicio.comprobarConexiones(ADMIN);
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoConexion.CONECTADA, de(resultado, SistemaHospitalario.HCE).estado()),
                    () -> assertEquals(1, resultado.alertas().size()));
        }

        @Test
        @DisplayName("Cada comprobación fallida añade una alerta nueva, la más reciente primero")
        void alertasMasRecientePrimero() {
            // Preparar
            servicio.guardarConexion(ADMIN, hceValida());
            sistemas.setDisponible(SistemaHospitalario.HCE, false);
            // Ejecutar
            servicio.comprobarConexiones(ADMIN);
            ResultadoIntegraciones resultado = servicio.comprobarConexiones(ADMIN);
            // Comprobar
            assertAll(
                    () -> assertEquals(2, resultado.alertas().size()),
                    () -> assertEquals("ALR-2", resultado.alertas().get(0).id()),
                    () -> assertEquals("ALR-1", resultado.alertas().get(1).id()));
        }

        @Test
        @DisplayName("Las listas del resultado no se pueden modificar")
        void resultadoDeSoloLectura() {
            ResultadoIntegraciones resultado = servicio.consultarIntegraciones(ADMIN);
            assertAll(
                    () -> assertThrows(UnsupportedOperationException.class, () -> resultado.sistemas().clear()),
                    () -> assertThrows(UnsupportedOperationException.class, () -> resultado.alertas().clear()));
        }
    }

    @Test
    @DisplayName("ERR: el servicio exige sus dependencias")
    void dependenciasObligatorias() {
        RegistroActividad registro = new RegistroActividad(eventos, RELOJ);
        MonitorIntegraciones monitor = new MonitorIntegraciones(registro, RELOJ);
        ControlAccesoAdministradorEnMemoria control = new ControlAccesoAdministradorEnMemoria(Set.of(ADMIN));
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new IntegracionesServiceImpl(null, conexiones, sistemas, monitor, registro)),
                () -> assertThrows(NullPointerException.class,
                        () -> new IntegracionesServiceImpl(control, null, sistemas, monitor, registro)),
                () -> assertThrows(NullPointerException.class,
                        () -> new IntegracionesServiceImpl(control, conexiones, null, monitor, registro)),
                () -> assertThrows(NullPointerException.class,
                        () -> new IntegracionesServiceImpl(control, conexiones, sistemas, null, registro)),
                () -> assertThrows(NullPointerException.class,
                        () -> new IntegracionesServiceImpl(control, conexiones, sistemas, monitor, null)));
    }
}
