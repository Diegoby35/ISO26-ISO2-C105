package es.uclm.esi.iso2.servidor.administrador.reportes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.IEventoSistemaRepository;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ControlAccesoAdministradorEnMemoria;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.Resumen;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorCasoDeUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorDia;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorTipoUsuario;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.IAccesoClinicoRepository;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;

@DisplayName("CU38 - Reportes de uso del sistema")
class ReportesUsoServiceTest {

    private static final String ADMIN = "ADMIN-1";
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    /** Hoy es el 13/12/2026 a las 10:00. */
    private static final LocalDate HOY = LocalDate.of(2026, 12, 13);
    private static final LocalDate AYER = HOY.minusDays(1);
    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA);

    private IEventoSistemaRepository eventos;
    private IAccesoClinicoRepository accesos;
    private IReportesUsoService servicio;

    @BeforeEach
    void preparar() {
        eventos = new EventoSistemaRepositoryEnMemoria();
        accesos = new AccesoClinicoRepositoryEnMemoria();
        // Eventos del sistema (CU34)
        evento("E1", dia(1, 8, 0), "MED-1", TipoEventoSistema.INICIO_SESION, "SSO", ResultadoEvento.CORRECTO);
        evento("E2", dia(1, 8, 30), ADMIN, TipoEventoSistema.CAMBIO_ROL, "CU33", ResultadoEvento.CORRECTO);
        evento("E3", dia(2, 9, 0), "MED-2", TipoEventoSistema.INICIO_SESION, "SSO", ResultadoEvento.DENEGADO);
        evento("E4", dia(2, 10, 0), "ADMVO-1", TipoEventoSistema.INICIO_SESION, "SSO", ResultadoEvento.CORRECTO);
        evento("E5", dia(3, 11, 0), "MED-2", TipoEventoSistema.CONSULTA_AUDITORIA, "CU35", ResultadoEvento.DENEGADO);
        evento("E6", dia(3, 12, 0), "", TipoEventoSistema.INICIO_SESION, "SSO", ResultadoEvento.FALLIDO);
        evento("E7", dia(3, 13, 0), ADMIN, TipoEventoSistema.FALLO_INTEGRACION, "CU36", ResultadoEvento.FALLIDO);
        evento("E8", LocalDateTime.of(2026, 11, 30, 23, 59), "MED-1", TipoEventoSistema.INICIO_SESION, "SSO",
                ResultadoEvento.CORRECTO);
        evento("E9", HOY.atTime(9, 0), ADMIN, TipoEventoSistema.CAMBIO_CONFIGURACION, "CU32", ResultadoEvento.CORRECTO);
        evento("E10", AYER.atTime(23, 59), "MED-1", TipoEventoSistema.CIERRE_SESION, "SSO", ResultadoEvento.CORRECTO);
        // Accesos a datos clínicos (CU35)
        acceso("A1", dia(1, 9, 0), "CU11", "MED-1", "PAC-1", OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        acceso("A2", dia(2, 10, 30), "CU25", "ADMVO-1", "PAC-2", OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
        acceso("A3", dia(3, 16, 0), "CU14", "MED-2", "PAC-1", OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
        acceso("A4", dia(3, 17, 0), "CU11", "MED-1", "PAC-3", OperacionClinica.DESCARGAR, ResultadoAcceso.PERMITIDO);
        acceso("A5", AYER.atTime(10, 0), "CU07", "PAC-1", "PAC-1", OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        acceso("A6", HOY.atTime(8, 0), "CU11", "MED-1", "PAC-1", OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        servicio = new ReportesUsoServiceImpl(new ControlAccesoAdministradorEnMemoria(Set.of(ADMIN)), eventos, accesos,
                new DirectorioRolesEnMemoria(FabricaReportesUso.ROLES_DE_EJEMPLO), new RegistroActividad(eventos, RELOJ),
                RELOJ);
    }

    private static LocalDateTime dia(int dia, int hora, int minuto) {
        return LocalDateTime.of(2026, 12, dia, hora, minuto);
    }

    private void evento(String id, LocalDateTime cuando, String usuario, TipoEventoSistema tipo, String cu,
                        ResultadoEvento resultado) {
        eventos.anadir(new EventoSistema(id, cuando, usuario, tipo, cu, "", resultado));
    }

    private void acceso(String id, LocalDateTime cuando, String cu, String usuario, String paciente,
                        OperacionClinica operacion, ResultadoAcceso resultado) {
        accesos.anadir(new AccesoClinico(id, cuando, cu, usuario, paciente, TipoRecursoClinico.CITA, null, operacion,
                resultado));
    }

    private ReporteUso reporte(LocalDate desde, LocalDate hasta, Rol tipo) {
        return servicio.generarReporte(ADMIN, new DatosReporteUso(desde, hasta, tipo));
    }

    private List<EventoSistema> generacionesRegistradas() {
        return eventos.obtenerTodos().stream().filter(e -> e.tipo() == TipoEventoSistema.GENERACION_REPORTE).toList();
    }

    @Nested
    @DisplayName("Permisos")
    class Permisos {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "MED-1", "ADMVO-1", "PAC-1", "admin-1"})
        @DisplayName("Solo el administrador del sistema genera y descarga reportes")
        void soloAdministrador(String usuario) {
            DatosReporteUso datos = new DatosReporteUso(DESDE, AYER, null);
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.generarReporte(usuario, datos)),
                    () -> assertThrows(SecurityException.class,
                            () -> servicio.exportarReporte(usuario, datos, FormatoReporte.CSV)));
        }

        @Test
        @DisplayName("El permiso se comprueba antes que los datos")
        void permisoAntesQueDatos() {
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.generarReporte("MED-1", null)),
                    () -> assertThrows(SecurityException.class,
                            () -> servicio.exportarReporte("MED-1", new DatosReporteUso(HOY, DESDE, null), null)));
        }

        @Test
        @DisplayName("El administrador con espacios alrededor también puede")
        void administradorConEspacios() {
            assertDoesNotThrow(() -> servicio.generarReporte(" " + ADMIN + " ", new DatosReporteUso(DESDE, AYER, null)));
        }
    }

    @Nested
    @DisplayName("Periodo histórico")
    class Periodo {

        @Test
        @DisplayName("Sin datos o sin alguna de las fechas no se genera")
        void periodoObligatorio() {
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.generarReporte(ADMIN, null)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.generarReporte(ADMIN, new DatosReporteUso(null, AYER, null))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.generarReporte(ADMIN, new DatosReporteUso(DESDE, null, null))));
        }

        @Test
        @DisplayName("La fecha inicial no puede ser posterior a la final")
        void fechasAlReves() {
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.generarReporte(ADMIN, new DatosReporteUso(AYER, DESDE, null)));
        }

        @Test
        @DisplayName("Separado del tiempo real: el periodo termina como muy tarde ayer (CA3)")
        void soloPeriodosCerrados() {
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> reporte(DESDE, HOY, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> reporte(HOY, HOY, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> reporte(DESDE, HOY.plusDays(5), null)),
                    () -> assertEquals(AYER, reporte(AYER, AYER, null).hasta()));
        }

        @Test
        @DisplayName("Hasta 366 días; 367 no")
        void periodoMaximo() {
            assertAll(
                    () -> assertEquals(366, reporte(AYER.minusDays(365), AYER, null).dias()),
                    () -> assertThrows(IllegalArgumentException.class, () -> reporte(AYER.minusDays(366), AYER, null)));
        }

        @Test
        @DisplayName("Un solo día cuenta el día entero, de las 0:00 a las 23:59")
        void unSoloDia() {
            ReporteUso ayer = reporte(AYER, AYER, null);
            assertAll(
                    () -> assertEquals(1, ayer.dias()),
                    () -> assertEquals(1, ayer.resumen().accesosClinicos()),
                    () -> assertEquals(2, ayer.resumen().usuariosActivos()));
        }

        @Test
        @DisplayName("Lo de antes del primer día y lo de hoy no entra")
        void extremosDelPeriodo() {
            ReporteUso r = reporte(DESDE, AYER, null);
            assertAll(
                    () -> assertEquals(2, r.resumen().iniciosSesion()),
                    () -> assertEquals(5, r.resumen().accesosClinicos()),
                    () -> assertEquals(2, r.resumen().accionesAdministracion()));
        }
    }

    @Nested
    @DisplayName("Contenido del reporte (CA1)")
    class Contenido {

        @Test
        @DisplayName("Resumen del periodo con todos los tipos de usuario")
        void resumen() {
            ReporteUso r = reporte(DESDE, AYER, null);
            assertAll(
                    () -> assertEquals(new Resumen(4, 2, 2, 2, 5, 2), r.resumen()),
                    () -> assertEquals(7, r.resumen().operaciones()),
                    () -> assertNull(r.tipoUsuario()),
                    () -> assertEquals(DESDE, r.desde()),
                    () -> assertEquals(AYER, r.hasta()),
                    () -> assertEquals(HOY.atTime(10, 0), r.generadoEn()));
        }

        @Test
        @DisplayName("Uso por tipo de usuario, con los que no están en el directorio aparte")
        void porTipoUsuario() {
            assertEquals(List.of(
                    new UsoPorTipoUsuario("PACIENTE", 1, 0, 1, 0),
                    new UsoPorTipoUsuario("MEDICO", 1, 1, 4, 2),
                    new UsoPorTipoUsuario("ADMINISTRATIVO", 1, 1, 1, 0),
                    new UsoPorTipoUsuario("ADMINISTRADOR", 1, 0, 1, 0),
                    new UsoPorTipoUsuario(ReporteUso.SIN_ROL_CONOCIDO, 0, 0, 0, 0)),
                    reporte(DESDE, AYER, null).porTipoUsuario());
        }

        @Test
        @DisplayName("Operaciones por caso de uso, de la más usada a la menos, sin las sesiones")
        void porCasoDeUso() {
            assertEquals(List.of(
                    new UsoPorCasoDeUso("CU11", 2, 0),
                    new UsoPorCasoDeUso("CU07", 1, 0),
                    new UsoPorCasoDeUso("CU14", 1, 1),
                    new UsoPorCasoDeUso("CU25", 1, 0),
                    new UsoPorCasoDeUso("CU33", 1, 0),
                    new UsoPorCasoDeUso("CU35", 1, 1)),
                    reporte(DESDE, AYER, null).porCasoDeUso());
        }

        @Test
        @DisplayName("Actividad de cada día con uso, en orden")
        void porDia() {
            assertEquals(List.of(
                    new UsoPorDia(LocalDate.of(2026, 12, 1), 1, 2),
                    new UsoPorDia(LocalDate.of(2026, 12, 2), 1, 1),
                    new UsoPorDia(LocalDate.of(2026, 12, 3), 0, 3),
                    new UsoPorDia(AYER, 0, 1)),
                    reporte(DESDE, AYER, null).porDia());
        }

        @Test
        @DisplayName("Los fallos de integración no cuentan como uso")
        void sinFallosDeIntegracion() {
            ReporteUso r = reporte(DESDE, AYER, null);
            assertAll(
                    () -> assertFalse(r.porCasoDeUso().stream().anyMatch(u -> u.casoDeUso().equals("CU36"))),
                    () -> assertEquals(1, r.porTipoUsuario().get(3).operaciones()));
        }

        @Test
        @DisplayName("Un usuario con solo intentos rechazados no es un usuario activo")
        void rechazadosNoSonActivos() {
            ReporteUso r = reporte(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 3), Rol.MEDICO);
            assertAll(
                    () -> assertEquals(1, r.resumen().usuariosActivos()),
                    () -> assertEquals(2, r.resumen().operacionesDenegadas()));
        }

        @Test
        @DisplayName("Periodo sin actividad: todo a cero y listas vacías, sin error")
        void periodoSinActividad() {
            ReporteUso r = reporte(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), null);
            assertAll(
                    () -> assertEquals(new Resumen(0, 0, 0, 0, 0, 0), r.resumen()),
                    () -> assertTrue(r.porCasoDeUso().isEmpty()),
                    () -> assertTrue(r.porDia().isEmpty()),
                    () -> assertEquals(4, r.porTipoUsuario().size()));
        }

        @Test
        @DisplayName("Las listas del reporte no se pueden modificar")
        void reporteInmutable() {
            ReporteUso r = reporte(DESDE, AYER, null);
            assertAll(
                    () -> assertThrows(UnsupportedOperationException.class, () -> r.porDia().clear()),
                    () -> assertThrows(UnsupportedOperationException.class, () -> r.porCasoDeUso().clear()),
                    () -> assertThrows(UnsupportedOperationException.class, () -> r.porTipoUsuario().clear()));
        }
    }

    @Nested
    @DisplayName("Filtro por tipo de usuario")
    class FiltroTipoUsuario {

        @Test
        @DisplayName("Solo cuenta lo de ese tipo de usuario")
        void soloMedicos() {
            ReporteUso r = reporte(DESDE, AYER, Rol.MEDICO);
            assertAll(
                    () -> assertEquals(Rol.MEDICO, r.tipoUsuario()),
                    () -> assertEquals(new Resumen(1, 1, 1, 1, 3, 2), r.resumen()),
                    () -> assertEquals(List.of(new UsoPorTipoUsuario("MEDICO", 1, 1, 4, 2)), r.porTipoUsuario()),
                    () -> assertEquals(List.of(new UsoPorCasoDeUso("CU11", 2, 0), new UsoPorCasoDeUso("CU14", 1, 1),
                            new UsoPorCasoDeUso("CU35", 1, 1)), r.porCasoDeUso()));
        }

        @Test
        @DisplayName("Un tipo sin actividad sale con su fila a cero")
        void tipoSinActividad() {
            ReporteUso r = reporte(DESDE, LocalDate.of(2026, 12, 3), Rol.PACIENTE);
            assertAll(
                    () -> assertEquals(new Resumen(0, 0, 0, 0, 0, 0), r.resumen()),
                    () -> assertEquals(List.of(new UsoPorTipoUsuario("PACIENTE", 0, 0, 0, 0)), r.porTipoUsuario()));
        }
    }

    @Nested
    @DisplayName("Descarga en CSV y PDF (CA2)")
    class Descarga {

        @Test
        @DisplayName("CSV con su nombre, la marca UTF-8 y los bloques del reporte")
        void csv() {
            ArchivoReporte archivo = servicio.exportarReporte(ADMIN, new DatosReporteUso(DESDE, AYER, null),
                    FormatoReporte.CSV);
            byte[] bytes = archivo.contenido();
            String texto = new String(bytes, StandardCharsets.UTF_8);
            assertAll(
                    () -> assertEquals("reporte-uso_2026-12-01_2026-12-12.csv", archivo.nombre()),
                    () -> assertEquals("text/csv; charset=utf-8", archivo.tipoMime()),
                    () -> assertEquals((byte) 0xEF, bytes[0]),
                    () -> assertTrue(texto.contains("Periodo;01/12/2026 - 12/12/2026\r\n")),
                    () -> assertTrue(texto.contains("Usuarios activos;4\r\n")),
                    () -> assertTrue(texto.contains("MEDICO;1;1;4;2\r\n")),
                    () -> assertTrue(texto.contains("CU11;2;0\r\n")),
                    () -> assertTrue(texto.contains("03/12/2026;0;3\r\n")));
        }

        @Test
        @DisplayName("PDF válido: cabecera, texto del reporte, tabla de referencias y fin de fichero")
        void pdf() {
            ArchivoReporte archivo = servicio.exportarReporte(ADMIN, new DatosReporteUso(DESDE, AYER, Rol.MEDICO),
                    FormatoReporte.PDF);
            String texto = new String(archivo.contenido(), StandardCharsets.ISO_8859_1);
            int inicioXref = Integer.parseInt(texto.substring(texto.indexOf("startxref\n") + 10,
                    texto.indexOf("\n%%EOF")).strip());
            assertAll(
                    () -> assertEquals("reporte-uso_2026-12-01_2026-12-12_medico.pdf", archivo.nombre()),
                    () -> assertEquals("application/pdf", archivo.tipoMime()),
                    () -> assertTrue(texto.startsWith("%PDF-1.4\n")),
                    () -> assertTrue(texto.endsWith("%%EOF\n")),
                    () -> assertTrue(texto.startsWith("xref", inicioXref)),
                    () -> assertTrue(texto.contains("(Reporte de uso del sistema)")),
                    () -> assertTrue(texto.contains("Tipo de usuario: MEDICO")),
                    () -> assertTrue(texto.contains("CU11")));
        }

        @Test
        @DisplayName("Ningún formato lleva identificadores de usuarios ni de pacientes (D-05)")
        void sinIdentificadores() {
            DatosReporteUso datos = new DatosReporteUso(DESDE, AYER, null);
            for (FormatoReporte formato : FormatoReporte.values()) {
                String texto = new String(servicio.exportarReporte(ADMIN, datos, formato).contenido(),
                        StandardCharsets.ISO_8859_1);
                assertAll(
                        () -> assertFalse(texto.contains("MED-1")),
                        () -> assertFalse(texto.contains("PAC-1")),
                        () -> assertFalse(texto.contains("ADMVO-1")));
            }
        }

        @Test
        @DisplayName("Sin formato no se descarga")
        void formatoObligatorio() {
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.exportarReporte(ADMIN, new DatosReporteUso(DESDE, AYER, null), null));
        }

        @Test
        @DisplayName("El CSV y el PDF tienen los mismos datos que el reporte en pantalla")
        void mismosDatos() {
            DatosReporteUso datos = new DatosReporteUso(DESDE, AYER, null);
            ReporteUso r = servicio.generarReporte(ADMIN, datos);
            String csv = new String(servicio.exportarReporte(ADMIN, datos, FormatoReporte.CSV).contenido(),
                    StandardCharsets.UTF_8);
            assertTrue(csv.contains("Accesos a datos clínicos;" + r.resumen().accesosClinicos() + "\r\n"));
        }
    }

    @Nested
    @DisplayName("Trazabilidad de las generaciones (CU34)")
    class Trazabilidad {

        @Test
        @DisplayName("Cada generación y cada descarga quedan en el registro de actividad")
        void registraGeneraciones() {
            DatosReporteUso datos = new DatosReporteUso(DESDE, AYER, null);
            servicio.generarReporte(ADMIN, datos);
            servicio.exportarReporte(ADMIN, datos, FormatoReporte.PDF);
            List<EventoSistema> registradas = generacionesRegistradas();
            assertAll(
                    () -> assertEquals(2, registradas.size()),
                    () -> assertTrue(registradas.stream().allMatch(e -> e.casoDeUso().equals("CU38")
                            && e.idUsuario().equals(ADMIN) && e.resultado() == ResultadoEvento.CORRECTO
                            && e.fechaHora().equals(HOY.atTime(10, 0)))),
                    () -> assertTrue(registradas.get(1).detalle().contains("PDF")));
        }

        @Test
        @DisplayName("Los intentos rechazados también quedan: denegado por permisos y fallido por filtros")
        void registraRechazos() {
            assertThrows(SecurityException.class, () -> servicio.generarReporte("MED-1", null));
            assertThrows(IllegalArgumentException.class, () -> servicio.generarReporte(ADMIN, null));
            List<EventoSistema> registradas = generacionesRegistradas();
            assertAll(
                    () -> assertEquals(ResultadoEvento.DENEGADO, registradas.get(0).resultado()),
                    () -> assertEquals("MED-1", registradas.get(0).idUsuario()),
                    () -> assertEquals(ResultadoEvento.FALLIDO, registradas.get(1).resultado()));
        }

        @Test
        @DisplayName("Generar el reporte no lo cambia ni modifica los registros de accesos")
        void noCambiaLosRegistros() {
            DatosReporteUso datos = new DatosReporteUso(DESDE, AYER, null);
            int accesosAntes = accesos.obtenerTodas().size();
            ReporteUso primero = servicio.generarReporte(ADMIN, datos);
            ReporteUso segundo = servicio.generarReporte(ADMIN, datos);
            assertAll(
                    () -> assertEquals(primero, segundo),
                    () -> assertEquals(accesosAntes, accesos.obtenerTodas().size()));
        }
    }

    @Nested
    @DisplayName("Construcción")
    class Construccion {

        @Test
        @DisplayName("Todas las dependencias son obligatorias")
        void dependenciasObligatorias() {
            var control = new ControlAccesoAdministradorEnMemoria(Set.of(ADMIN));
            var directorio = new DirectorioRolesEnMemoria(Map.of());
            var registro = new RegistroActividad(eventos, RELOJ);
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new ReportesUsoServiceImpl(null, eventos, accesos, directorio, registro, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ReportesUsoServiceImpl(control, null, accesos, directorio, registro, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ReportesUsoServiceImpl(control, eventos, null, directorio, registro, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ReportesUsoServiceImpl(control, eventos, accesos, null, registro, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ReportesUsoServiceImpl(control, eventos, accesos, directorio, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ReportesUsoServiceImpl(control, eventos, accesos, directorio, registro, null)));
        }

        @Test
        @DisplayName("La fábrica de ejemplo funciona sin datos previos")
        void fabricaDeEjemplo() {
            IReportesUsoService ejemplo = FabricaReportesUso.crearConDatosDeEjemplo();
            LocalDate ayer = LocalDate.now().minusDays(1);
            ReporteUso r = ejemplo.generarReporte(FabricaReportesUso.ADMINISTRADOR_EJEMPLO,
                    new DatosReporteUso(ayer.minusDays(29), ayer, null));
            assertEquals(new Resumen(0, 0, 0, 0, 0, 0), r.resumen());
        }

        @Test
        @DisplayName("El fichero copia su contenido para que no se cambie desde fuera")
        void archivoInmutable() {
            byte[] original = {1, 2, 3};
            ArchivoReporte archivo = new ArchivoReporte("a.csv", FormatoReporte.CSV, original);
            original[0] = 9;
            archivo.contenido()[1] = 9;
            assertArrayEquals(new byte[] {1, 2, 3}, archivo.contenido());
        }

        @Test
        @DisplayName("El directorio no conoce identificadores vacíos y quita los espacios")
        void directorio() {
            var directorio = new DirectorioRolesEnMemoria(Map.of("MED-1", Rol.MEDICO));
            assertAll(
                    () -> assertTrue(directorio.rolDe(null).isEmpty()),
                    () -> assertTrue(directorio.rolDe("  ").isEmpty()),
                    () -> assertTrue(directorio.rolDe("MED-9").isEmpty()),
                    () -> assertEquals(Rol.MEDICO, directorio.rolDe(" MED-1 ").orElseThrow()));
        }
    }
}
