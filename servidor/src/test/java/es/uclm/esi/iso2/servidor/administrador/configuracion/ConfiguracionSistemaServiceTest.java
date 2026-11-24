package es.uclm.esi.iso2.servidor.administrador.configuracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.administracion.citas.DatosCrearCita;
import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.administracion.citas.IGestionCitasAdminService;
import es.uclm.esi.iso2.servidor.administrador.auditoria.IControlAccesoAdministrador;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.ParametrosCitacionEnMemoria;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaSolicitudPruebas;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ISolicitudPruebasService;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests unitarios del CU32 - Configurar parámetros del sistema (issues #28 y #141). Solo JUnit Jupiter: el
 * control de acceso es una lambda y el catálogo y los parámetros, las implementaciones en memoria reales.
 * Los casos se agrupan por criterio de aceptación (CA) y aplican clases de equivalencia (CE), valores
 * límite (VL) y conjetura de errores (ERR).
 */
@DisplayName("CU32 - Configurar parámetros del sistema")
class ConfiguracionSistemaServiceTest {

    private static final String ADMINISTRADOR = "ADMIN-1";
    /** Lunes 23 de noviembre de 2026 a las 7:00 (UTC). */
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 23).atTime(7, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final IControlAccesoAdministrador controlAcceso = Set.of(ADMINISTRADOR)::contains;

    private CatalogoPruebasEnMemoria catalogo;
    private ParametrosCitacionEnMemoria parametros;
    private IConfiguracionSistemaService service;

    @BeforeEach
    void setUp() {
        catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        parametros = new ParametrosCitacionEnMemoria(HorarioCitacion.deEjemplo());
        service = new ConfiguracionSistemaServiceImpl(controlAcceso, catalogo, parametros);
    }

    private static DatosTipoPrueba tipo(String codigo, String nombre) {
        return new DatosTipoPrueba(codigo, nombre, Modalidad.ECOGRAFIA, "Vejiga llena", false, false, "");
    }

    private static List<String> codigos(ResultadoConfiguracion resultado) {
        return resultado.tiposPrueba().stream().map(TipoPrueba::codigo).toList();
    }

    @Nested
    @DisplayName("CA1 - El administrador configura tipos de prueba y horario de citación")
    class Configurar {

        @Test
        @DisplayName("CE: la consulta devuelve el catálogo y el horario vigentes, sin aviso")
        void consultaLaConfiguracion() {
            // Ejecutar
            ResultadoConfiguracion resultado = service.consultarConfiguracion(ADMINISTRADOR);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("RX-TORAX", "ECO-ABD", "MAMO", "TAC-ABD", "RM-RODILLA"), codigos(resultado)),
                    () -> assertEquals(HorarioCitacion.deEjemplo(), resultado.horario()),
                    () -> assertNull(resultado.aviso()));
        }

        @Test
        @DisplayName("CE: un código nuevo da de alta el tipo de prueba al final del catálogo")
        void daDeAltaUnTipoNuevo() {
            // Ejecutar
            ResultadoConfiguracion resultado = service.guardarTipoPrueba(ADMINISTRADOR,
                    new DatosTipoPrueba("ECO-PELV", "Ecografía pélvica", Modalidad.ECOGRAFIA, " Vejiga llena ",
                            false, false, null));
            // Comprobar
            TipoPrueba guardado = catalogo.buscarPorCodigo("ECO-PELV").orElseThrow();
            assertAll(
                    () -> assertEquals("ECO-PELV", codigos(resultado).get(5)),
                    () -> assertEquals("Tipo de prueba ECO-PELV dado de alta.", resultado.aviso()),
                    () -> assertEquals("Vejiga llena", guardado.requisitos().preparacionPrevia()),
                    () -> assertEquals("", guardado.requisitos().requisitosSeguridad()));
        }

        @Test
        @DisplayName("CE: un código que ya existe modifica ese tipo sin cambiar su posición ni duplicarlo")
        void modificaUnTipoExistente() {
            // Ejecutar
            ResultadoConfiguracion resultado = service.guardarTipoPrueba(ADMINISTRADOR,
                    new DatosTipoPrueba("MAMO", "Mamografía bilateral", Modalidad.MAMOGRAFIA, "", false, true,
                            "Avisar si hay implantes"));
            // Comprobar
            TipoPrueba guardado = catalogo.buscarPorCodigo("MAMO").orElseThrow();
            assertAll(
                    () -> assertEquals(5, resultado.tiposPrueba().size()),
                    () -> assertEquals("MAMO", codigos(resultado).get(2)),
                    () -> assertEquals("Mamografía bilateral", guardado.nombre()),
                    () -> assertTrue(guardado.requisitos().requiereConsentimiento()),
                    () -> assertEquals("Tipo de prueba MAMO modificado.", resultado.aviso()));
        }

        @Test
        @DisplayName("CE: el código se guarda sin espacios y en mayúsculas, así que 'mamo' modifica MAMO")
        void normalizaElCodigo() {
            // Ejecutar
            service.guardarTipoPrueba(ADMINISTRADOR, tipo("  mamo ", "Mamografía de cribado"));
            // Comprobar
            assertAll(
                    () -> assertEquals(5, catalogo.listarTipos().size()),
                    () -> assertEquals("Mamografía de cribado", catalogo.buscarPorCodigo("MAMO").orElseThrow().nombre()));
        }

        @Test
        @DisplayName("CE: guarda el nuevo horario de citación y lo devuelve")
        void guardaElHorario() {
            // Preparar
            Set<DayOfWeek> sabados = EnumSet.of(DayOfWeek.SATURDAY);
            // Ejecutar
            ResultadoConfiguracion resultado = service.guardarHorarioCitacion(ADMINISTRADOR,
                    new DatosHorarioCitacion(sabados, LocalTime.of(9, 0), LocalTime.of(14, 0)));
            // Comprobar
            HorarioCitacion esperado = new HorarioCitacion(sabados, LocalTime.of(9, 0), LocalTime.of(14, 0));
            assertAll(
                    () -> assertEquals(esperado, parametros.horario()),
                    () -> assertEquals(esperado, resultado.horario()),
                    () -> assertTrue(resultado.aviso().startsWith("Horario de citación guardado")));
        }
    }

    @Nested
    @DisplayName("CA2 - El sistema valida los datos antes de guardar la configuración")
    class Validacion {

        @ParameterizedTest(name = "código no válido: \"{0}\"")
        @ValueSource(strings = {"", "   ", "RX TORAX", "-RX", "RX-", "RX--TORAX", "RX_TORAX", "ÑU"})
        @DisplayName("ERR: rechaza códigos vacíos o con un formato no válido y no guarda nada")
        void rechazaCodigosNoValidos(String codigo) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> service.guardarTipoPrueba(ADMINISTRADOR, tipo(codigo, "Prueba")));
            assertEquals(5, catalogo.listarTipos().size());
        }

        @Test
        @DisplayName("VL: el código admite 20 caracteres y rechaza 21")
        void limiteDelCodigo() {
            // Preparar
            String veinte = "A".repeat(20);
            String veintiuno = "A".repeat(21);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(veinte, codigos(service.guardarTipoPrueba(ADMINISTRADOR, tipo(veinte, "Prueba"))).get(5)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.guardarTipoPrueba(ADMINISTRADOR, tipo(veintiuno, "Prueba"))));
        }

        @Test
        @DisplayName("VL: el nombre admite 100 caracteres y rechaza 101; vacío es obligatorio")
        void limiteDelNombre() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("A".repeat(100), service.guardarTipoPrueba(ADMINISTRADOR, tipo("N-100", "A".repeat(100)))
                            .tiposPrueba().get(5).nombre()),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.guardarTipoPrueba(ADMINISTRADOR, tipo("N-101", "A".repeat(101)))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.guardarTipoPrueba(ADMINISTRADOR, tipo("N-VACIO", " "))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.guardarTipoPrueba(ADMINISTRADOR, tipo("N-NULO", null))));
        }

        @Test
        @DisplayName("VL: preparación y requisitos de seguridad admiten 500 caracteres y rechazan 501")
        void limiteDeLosTextos() {
            // Preparar
            String quinientos = "x".repeat(500);
            String quinientosUno = "x".repeat(501);
            // Ejecutar y comprobar
            assertAll(
                    () -> service.guardarTipoPrueba(ADMINISTRADOR,
                            new DatosTipoPrueba("T-500", "Prueba", Modalidad.TAC, quinientos, true, true, quinientos)),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarTipoPrueba(ADMINISTRADOR,
                            new DatosTipoPrueba("T-501A", "Prueba", Modalidad.TAC, quinientosUno, false, false, ""))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarTipoPrueba(ADMINISTRADOR,
                            new DatosTipoPrueba("T-501B", "Prueba", Modalidad.TAC, "", false, false, quinientosUno))));
            assertEquals(6, catalogo.listarTipos().size());
        }

        @Test
        @DisplayName("ERR: la modalidad y los datos son obligatorios")
        void modalidadYDatosObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarTipoPrueba(ADMINISTRADOR,
                            new DatosTipoPrueba("SIN-MOD", "Prueba", null, "", false, false, ""))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarTipoPrueba(ADMINISTRADOR, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarHorarioCitacion(ADMINISTRADOR, null)));
        }

        @Test
        @DisplayName("ERR: rechaza un horario sin días, sin horas o con la apertura igual o posterior al cierre")
        void rechazaHorariosNoValidos() {
            // Preparar
            Set<DayOfWeek> lunes = EnumSet.of(DayOfWeek.MONDAY);
            LocalTime nueve = LocalTime.of(9, 0);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarHorarioCitacion(ADMINISTRADOR,
                            new DatosHorarioCitacion(Set.of(), nueve, LocalTime.of(14, 0)))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarHorarioCitacion(ADMINISTRADOR,
                            new DatosHorarioCitacion(null, nueve, LocalTime.of(14, 0)))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarHorarioCitacion(ADMINISTRADOR,
                            new DatosHorarioCitacion(lunes, null, LocalTime.of(14, 0)))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarHorarioCitacion(ADMINISTRADOR,
                            new DatosHorarioCitacion(lunes, nueve, null))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarHorarioCitacion(ADMINISTRADOR,
                            new DatosHorarioCitacion(lunes, nueve, nueve))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.guardarHorarioCitacion(ADMINISTRADOR,
                            new DatosHorarioCitacion(lunes, nueve, LocalTime.of(8, 59)))));
            assertEquals(HorarioCitacion.deEjemplo(), parametros.horario());
        }

        @Test
        @DisplayName("VL: acepta un horario con un minuto entre apertura y cierre")
        void horarioDeUnMinuto() {
            // Ejecutar
            ResultadoConfiguracion resultado = service.guardarHorarioCitacion(ADMINISTRADOR,
                    new DatosHorarioCitacion(EnumSet.of(DayOfWeek.MONDAY), LocalTime.of(9, 0), LocalTime.of(9, 1)));
            // Comprobar
            assertEquals(LocalTime.of(9, 1), resultado.horario().cierre());
        }
    }

    @Nested
    @DisplayName("CA3 - Los cambios se guardan y se aplican de inmediato al resto del sistema")
    class AplicacionInmediata {

        @Test
        @DisplayName("CE: un tipo de prueba recién dado de alta ya se puede solicitar en el CU11")
        void elCu11VeElTipoNuevo() {
            // Preparar: el CU11 monta su servicio con el mismo catálogo
            ISolicitudPruebasService cu11 = FabricaSolicitudPruebas.crearConDatosDeEjemplo(
                    new SolicitudRepositoryEnMemoria(), catalogo);
            DatosSolicitud solicitud = new DatosSolicitud("PAC-1", "ECO-PELV", "Dolor pélvico",
                    "Descartar quiste ovárico", Prioridad.ORDINARIA);
            assertThrows(IllegalArgumentException.class, () -> cu11.solicitarPrueba("MED-1", solicitud));
            // Ejecutar
            service.guardarTipoPrueba(ADMINISTRADOR, tipo("ECO-PELV", "Ecografía pélvica"));
            ResultadoSolicitud resultado = cu11.solicitarPrueba("MED-1", solicitud);
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoSolicitud.PENDIENTE, resultado.estado()),
                    () -> assertEquals("Vejiga llena", resultado.requisitos().preparacionPrevia()));
        }

        @Test
        @DisplayName("CE: el CU25 aplica el nuevo horario a la siguiente cita, sin tocar las ya dadas")
        void elCu25AplicaElHorarioNuevo() {
            // Preparar: el CU25 monta su servicio con los mismos parámetros de citación
            IGestionCitasAdminService cu25 = FabricaGestionCitasAdmin.crearConDatosDeEjemplo(
                    new CitaRepositoryEnMemoria(), RELOJ, parametros);
            String administrativo = FabricaGestionCitasAdmin.ADMINISTRATIVO_EJEMPLO;
            LocalDate martes = LocalDate.of(2026, 11, 24);
            LocalDate sabado = LocalDate.of(2026, 11, 28);
            String citaDelMartes = cu25.programarCita(administrativo, new DatosCrearCita("PAC-1",
                    TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1", martes.atTime(10, 0))).getIdCita();
            // Ejecutar: solo se cita los sábados por la mañana
            service.guardarHorarioCitacion(ADMINISTRADOR, new DatosHorarioCitacion(
                    EnumSet.of(DayOfWeek.SATURDAY), LocalTime.of(9, 0), LocalTime.of(14, 0)));
            // Comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> cu25.programarCita(administrativo,
                            new DatosCrearCita("PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                                    martes.atTime(11, 0)))),
                    () -> assertEquals(EstadoCita.PROGRAMADA, cu25.programarCita(administrativo,
                            new DatosCrearCita("PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                                    sabado.atTime(10, 0))).getEstado()),
                    () -> assertEquals(martes.atTime(10, 0), cu25.consultarCita(administrativo, citaDelMartes).getFechaHora()));
        }
    }

    @Nested
    @DisplayName("CA4 - Un usuario sin permisos de administrador no accede a la configuración")
    class Permisos {

        @ParameterizedTest(name = "usuario \"{0}\"")
        @ValueSource(strings = {"MED-1", "ADMVO-1", "admin-1", "", "   "})
        @DisplayName("ERR: rechaza a quien no es administrador en todas las operaciones y no cambia nada")
        void rechazaANoAdministradores(String usuario) {
            // Preparar
            DatosHorarioCitacion horario = new DatosHorarioCitacion(EnumSet.of(DayOfWeek.SUNDAY),
                    LocalTime.of(9, 0), LocalTime.of(10, 0));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> service.consultarConfiguracion(usuario)),
                    () -> assertThrows(SecurityException.class,
                            () -> service.guardarTipoPrueba(usuario, tipo("NUEVO", "Nueva prueba"))),
                    () -> assertThrows(SecurityException.class, () -> service.guardarHorarioCitacion(usuario, horario)));
            assertAll(
                    () -> assertFalse(catalogo.buscarPorCodigo("NUEVO").isPresent()),
                    () -> assertEquals(HorarioCitacion.deEjemplo(), parametros.horario()));
        }

        @Test
        @DisplayName("ERR: sin usuario se rechaza por permisos")
        void sinUsuario() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> service.consultarConfiguracion(null));
        }

        @Test
        @DisplayName("ERR: comprueba los permisos antes que los datos")
        void permisosAntesQueDatos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> service.guardarTipoPrueba("MED-1", null)),
                    () -> assertThrows(SecurityException.class, () -> service.guardarHorarioCitacion("MED-1", null)));
        }

        @Test
        @DisplayName("CE: el identificador del administrador se acepta con espacios alrededor")
        void administradorConEspacios() {
            // Ejecutar y comprobar
            assertEquals(5, service.consultarConfiguracion(" ADMIN-1 ").tiposPrueba().size());
        }
    }
}
