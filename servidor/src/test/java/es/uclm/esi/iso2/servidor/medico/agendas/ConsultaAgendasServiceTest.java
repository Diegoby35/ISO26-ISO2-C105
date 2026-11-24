package es.uclm.esi.iso2.servidor.medico.agendas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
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

import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;

/**
 * Tests unitarios del CU17 - Consulta de agendas de realización disponibles (issues #54 y #110).
 * Solo JUnit Jupiter: las dependencias se sustituyen por dobles escritos a mano y repositorios en memoria.
 * Los casos (C01-C26) salen de la tabla de docs/CU17/CU17-analisis-diseno-pruebas.md, se agrupan por
 * criterio de aceptación (CA) y aplican clases de equivalencia (CE), valores límite (VL) y conjetura de
 * errores (ERR). La disponibilidad de cada hueco la calcula el CU16, que aquí se usa tal cual (D-18).
 */
@DisplayName("CU17 - Consulta de agendas de realización disponibles")
class ConsultaAgendasServiceTest {

    // ---------- Datos de prueba (ficticios, D-08) ----------
    private static final String MEDICO = "MED-1";
    private static final String OTRO_MEDICO = "MED-2";
    private static final String NO_MEDICO = "ADM-1";

    private static final LocalDate HOY = LocalDate.of(2026, 11, 16);
    private static final LocalDate AYER = HOY.minusDays(1);
    private static final LocalDate MANANA = HOY.plusDays(1);
    private static final LocalDate PASADO_MANANA = HOY.plusDays(2);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static final LocalTime NUEVE = LocalTime.of(9, 0);
    private static final LocalTime NUEVE_Y_CUARTO = LocalTime.of(9, 15);
    private static final LocalTime NUEVE_Y_MEDIA = LocalTime.of(9, 30);
    private static final LocalTime NUEVE_Y_TRES_CUARTOS = LocalTime.of(9, 45);

    // ---------- Dobles de prueba escritos a mano ----------

    /** Espía: repositorio de agendas en memoria real que cuenta las llamadas a guardar(). */
    private static final class AgendasEspia extends AgendaRepositoryEnMemoria {
        int vecesGuardado = 0;

        @Override
        public void guardar(AgendaRealizacion agenda) {
            vecesGuardado++;
            super.guardar(agenda);
        }
    }

    /** Espía: repositorio de citas en memoria real que cuenta las llamadas a guardar(). */
    private static final class CitasEspia extends CitaRepositoryEnMemoria {
        int vecesGuardado = 0;

        @Override
        public Cita guardar(Cita cita) {
            vecesGuardado++;
            return super.guardar(cita);
        }
    }

    private final IControlAccesoMedico controlAcceso = Set.of(MEDICO, OTRO_MEDICO)::contains;
    private final ICatalogoPruebas catalogo = new CatalogoPruebasEnMemoria(List.of(
            new TipoPrueba("RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno()),
            new TipoPrueba("TAC-ABD", "TAC abdominal", Modalidad.TAC, RequisitosPrueba.ninguno())));

    private AgendasEspia agendas;
    private CitasEspia citas;
    private IConsultaAgendasService service;

    private static AgendaRealizacion agenda(String id, String sala, Modalidad modalidad, String medico,
                                            LocalDate fecha, LocalTime inicio) {
        return new AgendaRealizacion(id, sala, modalidad, medico, fecha, inicio, inicio.plusHours(1), 15);
    }

    private IConsultaAgendasService crearServicio(AgendasEspia repoAgendas, CitasEspia repoCitas) {
        IGestionAgendasService gestion = new GestionAgendasServiceImpl(controlAcceso, repoAgendas, repoCitas, RELOJ);
        return new ConsultaAgendasServiceImpl(controlAcceso, repoAgendas, catalogo, gestion, RELOJ);
    }

    private static DatosConsultaAgendas filtro(LocalDate desde, LocalDate hasta, Modalidad modalidad,
                                               String tipo, String sala) {
        return new DatosConsultaAgendas(desde, hasta, modalidad, tipo, sala);
    }

    private static List<String> ids(ResultadoConsultaAgendas resultado) {
        return resultado.agendas().stream().map(ResultadoAgenda::idAgenda).toList();
    }

    private static ResultadoAgenda agendaDe(ResultadoConsultaAgendas resultado, String idAgenda) {
        return resultado.agendas().stream().filter(a -> a.idAgenda().equals(idAgenda)).findFirst().orElseThrow();
    }

    private static HuecoAgenda huecoDe(ResultadoAgenda agenda, LocalTime hora) {
        return agenda.huecos().stream().filter(h -> h.inicio().equals(hora)).findFirst().orElseThrow();
    }

    @BeforeEach
    void setUp() {
        agendas = new AgendasEspia();
        citas = new CitasEspia();
        // Se guardan desordenadas a propósito, para comprobar el orden del resultado
        agendas.guardar(agenda("AG-TAC", "TAC-1", Modalidad.TAC, OTRO_MEDICO, PASADO_MANANA, NUEVE));
        agendas.guardar(agenda("AG-RX-TARDE", "SALA-RX-2", Modalidad.RADIOGRAFIA, OTRO_MEDICO, MANANA,
                LocalTime.of(16, 0)));
        AgendaRealizacion agendaRx = agenda("AG-RX", "SALA-RX-1", Modalidad.RADIOGRAFIA, MEDICO, MANANA, NUEVE);
        agendaRx.bloquear(NUEVE_Y_CUARTO, "Urgencias");
        agendas.guardar(agendaRx);
        // De 9:30 a 10:30; con el reloj a las 10:00, ya han empezado los huecos de las 9:30 y las 9:45
        agendas.guardar(agenda("AG-HOY", "ECO-1", Modalidad.ECOGRAFIA, MEDICO, HOY, NUEVE_Y_MEDIA));
        agendas.guardar(agenda("AG-AYER", "SALA-RX-1", Modalidad.RADIOGRAFIA, MEDICO, AYER, NUEVE));
        AgendaRealizacion realizada = agenda("AG-REALIZADA", "SALA-RX-1", Modalidad.RADIOGRAFIA, MEDICO,
                PASADO_MANANA.plusDays(1), NUEVE);
        realizada.marcarRealizada();
        agendas.guardar(realizada);
        // Cita activa a las 9:30 en la sala de AG-RX
        citas.guardar(new Cita("C-1", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                MANANA.atTime(NUEVE_Y_MEDIA)));
        agendas.vecesGuardado = 0;
        citas.vecesGuardado = 0;
        service = crearServicio(agendas, citas);
    }

    // =====================================================================
    @Nested
    @DisplayName("CA1 - Un médico autorizado consulta las agendas disponibles antes de realizar la prueba")
    class CA1AgendasDisponibles {

        @Test
        @DisplayName("C01 - Sin filtros: agendas no realizadas de hoy en adelante, ordenadas por fecha y hora")
        void sinFiltrosOrdenadas() {
            // Ejecutar
            ResultadoConsultaAgendas resultado = service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros());
            // Comprobar
            assertEquals(List.of("AG-HOY", "AG-RX", "AG-RX-TARDE", "AG-TAC"), ids(resultado));
        }

        @Test
        @DisplayName("C02 - (VL) La agenda de hoy aparece")
        void agendaDeHoyAparece() {
            // Ejecutar
            ResultadoConsultaAgendas resultado = service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros());
            // Comprobar
            assertTrue(ids(resultado).contains("AG-HOY"));
        }

        @Test
        @DisplayName("C03 - (VL) La agenda de ayer no aparece aunque no esté realizada")
        void agendaDeAyerNoAparece() {
            // Ejecutar
            ResultadoConsultaAgendas resultado = service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros());
            // Comprobar
            assertFalse(ids(resultado).contains("AG-AYER"));
        }

        @Test
        @DisplayName("C04 - Una agenda realizada no aparece")
        void agendaRealizadaNoAparece() {
            // Ejecutar
            ResultadoConsultaAgendas resultado = service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros());
            // Comprobar
            assertFalse(ids(resultado).contains("AG-REALIZADA"));
        }

        @Test
        @DisplayName("C05 - (ERR) Sin agendas, el resultado es vacío y no un error")
        void sinAgendasResultadoVacio() {
            // Preparar
            IConsultaAgendasService vacio = crearServicio(new AgendasEspia(), new CitasEspia());
            // Ejecutar
            ResultadoConsultaAgendas resultado = vacio.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros());
            // Comprobar
            assertAll(
                    () -> assertTrue(resultado.estaVacio()),
                    () -> assertEquals(0, resultado.totalHuecosLibres()));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("CA2 - Se muestra la disponibilidad vigente y la información para decidir la asignación")
    class CA2DisponibilidadYFiltros {

        @Test
        @DisplayName("C06 - Cada agenda trae sala, modalidad, médico responsable, fecha y huecos")
        void informacionDeLaAgenda() {
            // Ejecutar
            ResultadoAgenda rx = agendaDe(service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros()), "AG-RX");
            // Comprobar
            assertAll(
                    () -> assertEquals("SALA-RX-1", rx.idSalaOEquipo()),
                    () -> assertEquals(Modalidad.RADIOGRAFIA, rx.modalidad()),
                    () -> assertEquals(MEDICO, rx.idMedicoResponsable()),
                    () -> assertEquals(MANANA, rx.fecha()),
                    () -> assertEquals(4, rx.huecos().size()));
        }

        @Test
        @DisplayName("C07 - Cada hueco indica si está libre, bloqueado (con su motivo) u ocupado por una cita")
        void estadoDeLosHuecos() {
            // Ejecutar
            ResultadoConsultaAgendas resultado = service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros());
            ResultadoAgenda rx = agendaDe(resultado, "AG-RX");
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoHueco.LIBRE, huecoDe(rx, NUEVE).estado()),
                    () -> assertEquals(EstadoHueco.BLOQUEADO, huecoDe(rx, NUEVE_Y_CUARTO).estado()),
                    () -> assertEquals("Urgencias", huecoDe(rx, NUEVE_Y_CUARTO).motivoBloqueo()),
                    () -> assertEquals(EstadoHueco.OCUPADO, huecoDe(rx, NUEVE_Y_MEDIA).estado()),
                    () -> assertEquals(EstadoHueco.LIBRE, huecoDe(rx, NUEVE_Y_TRES_CUARTOS).estado()),
                    () -> assertEquals(2, rx.huecosLibres()),
                    // AG-RX-TARDE y AG-TAC tienen sus 4 huecos libres; AG-RX, 2, y AG-HOY, los 2 que no han empezado
                    () -> assertEquals(12, resultado.totalHuecosLibres()));
        }

        @ParameterizedTest(name = "hueco de hoy a las {0}: vigente = {1}")
        @CsvSource({"09:30, false", "09:45, false", "10:00, true", "10:15, true"})
        @DisplayName("C27 - (VL) De la agenda de hoy solo se muestran los huecos que no han empezado (ahora = 10:00)")
        void huecosVigentesDeHoy(LocalTime hora, boolean vigente) {
            // Ejecutar
            ResultadoAgenda hoy = agendaDe(service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros()), "AG-HOY");
            // Comprobar
            assertEquals(vigente, hoy.huecos().stream().anyMatch(h -> h.inicio().equals(hora)));
        }

        @Test
        @DisplayName("C28 - Una agenda de hoy que ya ha terminado no aparece; la de mañana a la misma hora sí")
        void agendaDeHoyTerminada() {
            // Preparar: de 8:00 a 9:00 de hoy, todo pasado
            agendas.guardar(agenda("AG-HOY-TEMPRANO", "ECO-2", Modalidad.ECOGRAFIA, MEDICO, HOY, LocalTime.of(8, 0)));
            agendas.guardar(agenda("AG-MANANA-TEMPRANO", "ECO-2", Modalidad.ECOGRAFIA, MEDICO, MANANA,
                    LocalTime.of(8, 0)));
            // Ejecutar
            List<String> resultado = ids(service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros()));
            // Comprobar
            assertAll(
                    () -> assertFalse(resultado.contains("AG-HOY-TEMPRANO")),
                    () -> assertTrue(resultado.contains("AG-MANANA-TEMPRANO")));
        }

        @Test
        @DisplayName("C29 - Una agenda sin huecos libres se sigue mostrando, con 0 libres, como información")
        void agendaCompletaSeMuestra() {
            // Preparar: los 4 huecos de AG-TAC bloqueados
            AgendaRealizacion tac = agendas.buscarPorId("AG-TAC").orElseThrow();
            for (LocalTime hora : tac.horasDeHueco()) {
                tac.bloquear(hora, "Mantenimiento");
            }
            agendas.guardar(tac);
            // Ejecutar
            ResultadoAgenda completa = agendaDe(service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros()),
                    "AG-TAC");
            // Comprobar
            assertAll(
                    () -> assertEquals(0, completa.huecosLibres()),
                    () -> assertEquals(4, completa.huecos().size()));
        }

        @Test
        @DisplayName("C08 - Filtro por modalidad: solo las agendas de esa modalidad")
        void filtroPorModalidad() {
            // Ejecutar
            ResultadoConsultaAgendas resultado =
                    service.consultarAgendas(MEDICO, filtro(null, null, Modalidad.RADIOGRAFIA, null, null));
            // Comprobar
            assertEquals(List.of("AG-RX", "AG-RX-TARDE"), ids(resultado));
        }

        @Test
        @DisplayName("C09 - Filtro por una modalidad sin agendas: resultado vacío")
        void modalidadSinAgendas() {
            // Ejecutar
            ResultadoConsultaAgendas resultado =
                    service.consultarAgendas(MEDICO, filtro(null, null, Modalidad.MAMOGRAFIA, null, null));
            // Comprobar
            assertTrue(resultado.estaVacio());
        }

        @Test
        @DisplayName("C10 - Filtro por tipo de prueba: se traduce a su modalidad con el catálogo")
        void filtroPorTipoDePrueba() {
            // Ejecutar
            ResultadoConsultaAgendas resultado =
                    service.consultarAgendas(MEDICO, filtro(null, null, null, "TAC-ABD", null));
            // Comprobar
            assertEquals(List.of("AG-TAC"), ids(resultado));
        }

        @Test
        @DisplayName("C11 - Un tipo de prueba que no está en el catálogo es un dato no válido")
        void tipoDePruebaInexistente() {
            // Preparar
            DatosConsultaAgendas datos = filtro(null, null, null, "NO-EXISTE", null);
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> service.consultarAgendas(MEDICO, datos));
        }

        @ParameterizedTest(name = "tipo = [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("C12 - (ERR) Un tipo de prueba vacío o en blanco no filtra")
        void tipoDePruebaVacioNoFiltra(String tipo) {
            // Ejecutar
            ResultadoConsultaAgendas resultado = service.consultarAgendas(MEDICO, filtro(null, null, null, tipo, null));
            // Comprobar
            assertEquals(4, resultado.agendas().size());
        }

        @Test
        @DisplayName("C13 - (ERR) Tipo de prueba y modalidad incompatibles: los filtros se combinan y no hay resultados")
        void filtrosIncompatibles() {
            // Ejecutar
            ResultadoConsultaAgendas resultado =
                    service.consultarAgendas(MEDICO, filtro(null, null, Modalidad.RADIOGRAFIA, "TAC-ABD", null));
            // Comprobar
            assertTrue(resultado.estaVacio());
        }

        @ParameterizedTest(name = "sala = [{0}]")
        @ValueSource(strings = {"SALA-RX-1", "  SALA-RX-1  "})
        @DisplayName("C14 - Filtro por sala o equipo, ignorando los espacios de alrededor")
        void filtroPorSala(String sala) {
            // Ejecutar
            ResultadoConsultaAgendas resultado = service.consultarAgendas(MEDICO, filtro(null, null, null, null, sala));
            // Comprobar
            assertEquals(List.of("AG-RX"), ids(resultado));
        }

        @Test
        @DisplayName("C15 - Filtro por una sala que no existe: resultado vacío")
        void salaInexistente() {
            // Ejecutar
            ResultadoConsultaAgendas resultado =
                    service.consultarAgendas(MEDICO, filtro(null, null, null, null, "SALA-X"));
            // Comprobar
            assertTrue(resultado.estaVacio());
        }

        @Test
        @DisplayName("C16 - (VL) Rango de fechas: solo las agendas de esos días")
        void rangoDeFechas() {
            // Ejecutar
            ResultadoConsultaAgendas resultado =
                    service.consultarAgendas(MEDICO, filtro(MANANA, PASADO_MANANA, null, null, null));
            // Comprobar
            assertEquals(List.of("AG-RX", "AG-RX-TARDE", "AG-TAC"), ids(resultado));
        }

        @Test
        @DisplayName("C17 - (VL) Fecha desde igual a fecha hasta: solo las agendas de ese día")
        void unSoloDia() {
            // Ejecutar
            ResultadoConsultaAgendas resultado =
                    service.consultarAgendas(MEDICO, filtro(MANANA, MANANA, null, null, null));
            // Comprobar
            assertEquals(List.of("AG-RX", "AG-RX-TARDE"), ids(resultado));
        }

        @Test
        @DisplayName("C18 - (VL) Una fecha desde anterior a hoy es un dato no válido")
        void desdeAyer() {
            // Preparar
            DatosConsultaAgendas datos = filtro(AYER, null, null, null, null);
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> service.consultarAgendas(MEDICO, datos));
        }

        @Test
        @DisplayName("C19 - (VL) Una fecha hasta anterior a la fecha desde es un dato no válido")
        void hastaAnteriorADesde() {
            // Preparar
            DatosConsultaAgendas datos = filtro(MANANA, HOY, null, null, null);
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> service.consultarAgendas(MEDICO, datos));
        }

        @Test
        @DisplayName("C20 - (ERR) Los datos de la consulta son obligatorios")
        void datosNulos() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> service.consultarAgendas(MEDICO, null));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("CA3 - La consulta no modifica ni bloquea la agenda")
    class CA3SoloLectura {

        @Test
        @DisplayName("C21 - No se guarda nada en agendas ni en citas y los bloqueos siguen igual")
        void noGuardaNada() {
            // Ejecutar
            service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros());
            // Comprobar
            AgendaRealizacion rx = agendas.buscarPorId("AG-RX").orElseThrow();
            assertAll(
                    () -> assertEquals(0, agendas.vecesGuardado),
                    () -> assertEquals(0, citas.vecesGuardado),
                    () -> assertEquals(1, rx.bloqueos().size()),
                    () -> assertTrue(rx.estaBloqueado(NUEVE_Y_CUARTO)));
        }

        @Test
        @DisplayName("C22 - Consultar dos veces seguidas da el mismo resultado")
        void consultaRepetible() {
            // Ejecutar
            ResultadoConsultaAgendas primera = service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros());
            ResultadoConsultaAgendas segunda = service.consultarAgendas(MEDICO, DatosConsultaAgendas.sinFiltros());
            // Comprobar
            assertEquals(primera, segunda);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("CA4 - Solo pueden consultar los médicos autorizados")
    class CA4Permisos {

        @ParameterizedTest(name = "usuario = [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {NO_MEDICO, "   "})
        @DisplayName("C23 - Un usuario que no es médico autorizado recibe SecurityException")
        void sinPermisos(String usuario) {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class,
                    () -> service.consultarAgendas(usuario, DatosConsultaAgendas.sinFiltros()));
        }

        @Test
        @DisplayName("C24 - (ERR) Los permisos se comprueban antes que los datos")
        void permisosAntesQueDatos() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> service.consultarAgendas(NO_MEDICO, null));
        }

        @Test
        @DisplayName("C25 - Un médico ve también las agendas de otros médicos, pero solo gestiona las suyas")
        void otroMedicoVeTodas() {
            // Ejecutar
            ResultadoConsultaAgendas resultado =
                    service.consultarAgendas(OTRO_MEDICO, DatosConsultaAgendas.sinFiltros());
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("AG-HOY", "AG-RX", "AG-RX-TARDE", "AG-TAC"), ids(resultado)),
                    () -> assertFalse(agendaDe(resultado, "AG-RX").gestionable()),
                    () -> assertTrue(agendaDe(resultado, "AG-TAC").gestionable()));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Construcción del servicio")
    class Construccion {

        @Test
        @DisplayName("C26 - (ERR) Rechaza dependencias nulas")
        void dependenciasNulas() {
            // Preparar
            IGestionAgendasService gestion = new GestionAgendasServiceImpl(controlAcceso, agendas, citas, RELOJ);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaAgendasServiceImpl(null, agendas, catalogo, gestion, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaAgendasServiceImpl(controlAcceso, null, catalogo, gestion, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaAgendasServiceImpl(controlAcceso, agendas, null, gestion, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaAgendasServiceImpl(controlAcceso, agendas, catalogo, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaAgendasServiceImpl(controlAcceso, agendas, catalogo, gestion, null)));
        }
    }
}
