package es.uclm.esi.iso2.servidor.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests unitarios del CU14 - Gestión de solicitudes de pruebas (issues #51 y #104).
 * Solo JUnit Jupiter: el control de acceso es una lambda y el repositorio es el real en memoria con un
 * espía que cuenta las escrituras, para comprobar que una operación rechazada no altera ningún dato.
 */
@DisplayName("CU14 - Gestión de solicitudes de pruebas")
class GestionSolicitudesServiceTest {

    // ---------- Datos de prueba (ficticios, D-08) ----------
    private static final String MEDICO = "MED-1";
    private static final String OTRO_MEDICO = "MED-2";
    private static final String NO_MEDICO = "ADM-1";

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 21, 10, 0);

    private static final TipoPrueba RX_TORAX = new TipoPrueba(
            "RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno());
    private static final TipoPrueba TAC_ABDOMINAL = new TipoPrueba(
            "TAC-ABD", "TAC abdominal con contraste", Modalidad.TAC, RequisitosPrueba.ninguno());

    private static final String PENDIENTE = "SOL-P";
    private static final String CITADA = "SOL-C";
    private static final String REALIZADA = "SOL-R";
    private static final String CANCELADA = "SOL-X";
    private static final String DE_OTRO = "SOL-O";
    private static final String TIPO_RETIRADO = "SOL-T";

    // ---------- Dobles de prueba escritos a mano ----------

    /** Espía: repositorio en memoria real que además cuenta las llamadas a guardar(). */
    private static final class RepositorioEspia extends SolicitudRepositoryEnMemoria {
        int vecesGuardado = 0;

        @Override
        public void guardar(SolicitudPruebaDiagnostica solicitud) {
            vecesGuardado++;
            super.guardar(solicitud);
        }
    }

    private final IControlAccesoMedico controlAcceso = Set.of(MEDICO, OTRO_MEDICO)::contains;

    private RepositorioEspia repositorio;
    private IGestionSolicitudesService service;

    @BeforeEach
    void setUp() {
        repositorio = new RepositorioEspia();
        repositorio.guardar(solicitud(PENDIENTE, MEDICO, AHORA.minusHours(1), EstadoSolicitud.PENDIENTE));
        repositorio.guardar(solicitud(CITADA, MEDICO, AHORA.minusDays(2), EstadoSolicitud.CITADA));
        repositorio.guardar(solicitud(REALIZADA, MEDICO, AHORA.minusDays(10), EstadoSolicitud.REALIZADA));
        repositorio.guardar(solicitud(CANCELADA, MEDICO, AHORA.minusDays(5), EstadoSolicitud.CANCELADA));
        repositorio.guardar(solicitud(DE_OTRO, OTRO_MEDICO, AHORA, EstadoSolicitud.PENDIENTE));
        repositorio.guardar(new SolicitudPruebaDiagnostica(TIPO_RETIRADO, "PAC-1", MEDICO, "RETIRADA",
                "Indicación", "Justificación", Prioridad.ORDINARIA, AHORA.minusDays(30), EstadoSolicitud.INFORMADA));
        repositorio.vecesGuardado = 0;
        service = new GestionSolicitudesServiceImpl(controlAcceso,
                new CatalogoPruebasEnMemoria(List.of(RX_TORAX, TAC_ABDOMINAL)), repositorio);
    }

    private static SolicitudPruebaDiagnostica solicitud(String id, String medico, LocalDateTime fecha,
                                                        EstadoSolicitud estado) {
        return new SolicitudPruebaDiagnostica(id, "PAC-1", medico, RX_TORAX.codigo(), "Tos persistente",
                "Descartar neumonía", Prioridad.PREFERENTE, fecha, estado);
    }

    private static DatosModificacionSolicitud cambio(String idSolicitud) {
        return new DatosModificacionSolicitud(idSolicitud, TAC_ABDOMINAL.codigo(), "  Dolor abdominal  ",
                " Valorar apendicitis ", Prioridad.URGENTE);
    }

    private SolicitudPruebaDiagnostica guardada(String id) {
        return repositorio.buscarPorId(id).orElseThrow();
    }

    // =====================================================================
    @Nested
    @DisplayName("CA1 - El médico consulta sus solicitudes")
    class CA1Consulta {

        @Test
        @DisplayName("devuelve solo las solicitudes que prescribió, de la más reciente a la más antigua")
        void soloLasSuyasOrdenadas() {
            // Ejecutar
            List<ResultadoGestionSolicitud> resultado = service.consultarSolicitudes(MEDICO);
            // Comprobar
            assertEquals(List.of(PENDIENTE, CITADA, CANCELADA, REALIZADA, TIPO_RETIRADO),
                    resultado.stream().map(ResultadoGestionSolicitud::idSolicitud).toList());
        }

        @Test
        @DisplayName("a igual fecha, ordena por identificador para que el orden sea estable")
        void empateOrdenadoPorId() {
            // Preparar
            repositorio.guardar(solicitud("SOL-B", OTRO_MEDICO, AHORA, EstadoSolicitud.PENDIENTE));
            repositorio.guardar(solicitud("SOL-A", OTRO_MEDICO, AHORA, EstadoSolicitud.PENDIENTE));
            // Ejecutar
            List<ResultadoGestionSolicitud> resultado = service.consultarSolicitudes(OTRO_MEDICO);
            // Comprobar
            assertEquals(List.of("SOL-A", "SOL-B", DE_OTRO),
                    resultado.stream().map(ResultadoGestionSolicitud::idSolicitud).toList());
        }

        @Test
        @DisplayName("un médico sin solicitudes recibe una lista vacía, no un error")
        void sinSolicitudes() {
            // Preparar
            IGestionSolicitudesService vacio = new GestionSolicitudesServiceImpl(controlAcceso,
                    new CatalogoPruebasEnMemoria(List.of(RX_TORAX)), new SolicitudRepositoryEnMemoria());
            // Ejecutar y comprobar
            assertTrue(vacio.consultarSolicitudes(MEDICO).isEmpty());
        }

        @Test
        @DisplayName("cada solicitud trae sus datos y el nombre del tipo de prueba del catálogo")
        void datosDeCadaSolicitud() {
            // Ejecutar
            ResultadoGestionSolicitud r = service.consultarSolicitud(MEDICO, PENDIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals("PAC-1", r.idPaciente()),
                    () -> assertEquals(RX_TORAX.codigo(), r.codigoTipoPrueba()),
                    () -> assertEquals(RX_TORAX.nombre(), r.nombreTipoPrueba()),
                    () -> assertEquals("Tos persistente", r.indicacionClinica()),
                    () -> assertEquals("Descartar neumonía", r.justificacion()),
                    () -> assertEquals(Prioridad.PREFERENTE, r.prioridad()),
                    () -> assertEquals(AHORA.minusHours(1), r.fechaSolicitud()),
                    () -> assertEquals(EstadoSolicitud.PENDIENTE, r.estado()));
        }

        @Test
        @DisplayName("si el tipo de prueba ya no está en el catálogo, muestra su código como nombre")
        void tipoRetiradoDelCatalogo() {
            // Ejecutar y comprobar
            assertEquals("RETIRADA", service.consultarSolicitud(MEDICO, TIPO_RETIRADO).nombreTipoPrueba());
        }

        @Test
        @DisplayName("consultar no modifica ningún dato")
        void consultarNoEscribe() {
            // Ejecutar
            service.consultarSolicitudes(MEDICO);
            service.consultarSolicitud(MEDICO, CITADA);
            // Comprobar
            assertEquals(0, repositorio.vecesGuardado);
        }

        @Test
        @DisplayName("ofrece el catálogo de tipos de prueba para el formulario de modificación")
        void catalogo() {
            // Ejecutar y comprobar
            assertEquals(List.of(RX_TORAX, TAC_ABDOMINAL), service.consultarCatalogo());
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("CA2 - El sistema solo deja actuar al médico sobre sus propias solicitudes")
    class CA2SoloLasSuyas {

        @Test
        @DisplayName("no puede ver el detalle de la solicitud de otro médico")
        void noVeLaDeOtro() {
            assertThrows(SecurityException.class, () -> service.consultarSolicitud(MEDICO, DE_OTRO));
        }

        @Test
        @DisplayName("no puede modificar la solicitud de otro médico y no se guarda nada")
        void noModificaLaDeOtro() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> service.modificarSolicitud(MEDICO, cambio(DE_OTRO)));
            // Comprobar
            assertAll(
                    () -> assertEquals(0, repositorio.vecesGuardado),
                    () -> assertEquals(RX_TORAX.codigo(), guardada(DE_OTRO).codigoTipoPrueba()));
        }

        @Test
        @DisplayName("no puede eliminar la solicitud de otro médico y sigue pendiente")
        void noEliminaLaDeOtro() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> service.eliminarSolicitud(MEDICO, DE_OTRO));
            // Comprobar
            assertAll(
                    () -> assertEquals(0, repositorio.vecesGuardado),
                    () -> assertEquals(EstadoSolicitud.PENDIENTE, guardada(DE_OTRO).estado()));
        }

        @ParameterizedTest(name = "id de solicitud \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"SOL-NO-EXISTE"})
        @DisplayName("una solicitud inexistente da el mismo error que una ajena, para no revelar cuáles existen")
        void inexistenteMismoErrorQueAjena(String idSolicitud) {
            // Ejecutar
            SecurityException inexistente = assertThrows(SecurityException.class,
                    () -> service.eliminarSolicitud(MEDICO, idSolicitud));
            SecurityException ajena = assertThrows(SecurityException.class,
                    () -> service.eliminarSolicitud(MEDICO, DE_OTRO));
            // Comprobar
            assertEquals(ajena.getMessage(), inexistente.getMessage());
        }

        @Test
        @DisplayName("el mensaje de error no incluye el identificador de la solicitud ajena")
        void mensajeSinIdentificadores() {
            SecurityException e = assertThrows(SecurityException.class,
                    () -> service.consultarSolicitud(MEDICO, DE_OTRO));
            assertFalse(e.getMessage().contains(DE_OTRO));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("CA3 - Las operaciones de gestión solo se aplican a solicitudes no realizadas (PENDIENTE)")
    class CA3SegunEstado {

        @Test
        @DisplayName("modifica una solicitud pendiente y devuelve la solicitud actualizada")
        void modificaPendiente() {
            // Ejecutar
            ResultadoGestionSolicitud r = service.modificarSolicitud(MEDICO, cambio(PENDIENTE));
            // Comprobar
            SolicitudPruebaDiagnostica s = guardada(PENDIENTE);
            assertAll(
                    () -> assertEquals(TAC_ABDOMINAL.codigo(), r.codigoTipoPrueba()),
                    () -> assertEquals(TAC_ABDOMINAL.nombre(), r.nombreTipoPrueba()),
                    () -> assertEquals("Dolor abdominal", r.indicacionClinica()),
                    () -> assertEquals("Valorar apendicitis", r.justificacion()),
                    () -> assertEquals(Prioridad.URGENTE, r.prioridad()),
                    () -> assertTrue(r.gestionable()),
                    () -> assertEquals(1, repositorio.vecesGuardado),
                    () -> assertEquals(TAC_ABDOMINAL.codigo(), s.codigoTipoPrueba()),
                    () -> assertEquals("Dolor abdominal", s.indicacionClinica()));
        }

        @Test
        @DisplayName("al modificar se conservan el paciente, el prescriptor, la fecha y el estado")
        void modificarConservaLoInmutable() {
            // Ejecutar
            service.modificarSolicitud(MEDICO, cambio(PENDIENTE));
            // Comprobar
            SolicitudPruebaDiagnostica s = guardada(PENDIENTE);
            assertAll(
                    () -> assertEquals("PAC-1", s.idPaciente()),
                    () -> assertEquals(MEDICO, s.idMedicoPrescriptor()),
                    () -> assertEquals(AHORA.minusHours(1), s.fechaSolicitud()),
                    () -> assertEquals(EstadoSolicitud.PENDIENTE, s.estado()));
        }

        @Test
        @DisplayName("eliminar una pendiente la cancela (borrado lógico) y la conserva en el repositorio")
        void eliminaPendiente() {
            // Ejecutar
            ResultadoGestionSolicitud r = service.eliminarSolicitud(MEDICO, PENDIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoSolicitud.CANCELADA, r.estado()),
                    () -> assertFalse(r.gestionable()),
                    () -> assertEquals(EstadoSolicitud.CANCELADA, guardada(PENDIENTE).estado()),
                    () -> assertEquals(1, repositorio.vecesGuardado),
                    () -> assertTrue(service.consultarSolicitudes(MEDICO).stream()
                            .anyMatch(x -> x.idSolicitud().equals(PENDIENTE))));
        }

        @ParameterizedTest(name = "estado {0}")
        @EnumSource(value = EstadoSolicitud.class, names = "PENDIENTE", mode = EnumSource.Mode.EXCLUDE)
        @DisplayName("solo es gestionable la solicitud PENDIENTE")
        void gestionableSegunEstado(EstadoSolicitud estado) {
            // Preparar
            repositorio.guardar(solicitud("SOL-E", MEDICO, AHORA, estado));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertFalse(service.consultarSolicitud(MEDICO, "SOL-E").gestionable()),
                    () -> assertTrue(service.consultarSolicitud(MEDICO, PENDIENTE).gestionable()));
        }

        @ParameterizedTest(name = "solicitud {0}")
        @ValueSource(strings = {CITADA, REALIZADA, CANCELADA, TIPO_RETIRADO})
        @DisplayName("no se puede modificar una solicitud que no está pendiente, y no cambia nada")
        void noModificaNoPendiente(String idSolicitud) {
            // Preparar
            SolicitudPruebaDiagnostica antes = guardada(idSolicitud);
            // Ejecutar
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> service.modificarSolicitud(MEDICO, cambio(idSolicitud)));
            // Comprobar
            assertAll(
                    () -> assertTrue(e.getMessage().contains(antes.estado().name())),
                    () -> assertEquals(antes, guardada(idSolicitud)),
                    () -> assertEquals(0, repositorio.vecesGuardado));
        }

        @ParameterizedTest(name = "solicitud {0}")
        @ValueSource(strings = {CITADA, REALIZADA, CANCELADA, TIPO_RETIRADO})
        @DisplayName("no se puede eliminar una solicitud que no está pendiente, y no cambia nada")
        void noEliminaNoPendiente(String idSolicitud) {
            // Preparar
            SolicitudPruebaDiagnostica antes = guardada(idSolicitud);
            // Ejecutar
            assertThrows(IllegalStateException.class, () -> service.eliminarSolicitud(MEDICO, idSolicitud));
            // Comprobar
            assertAll(
                    () -> assertEquals(antes, guardada(idSolicitud)),
                    () -> assertEquals(0, repositorio.vecesGuardado));
        }

        @Test
        @DisplayName("una solicitud ya eliminada no se puede volver a eliminar")
        void noSeEliminaDosVeces() {
            // Preparar
            service.eliminarSolicitud(MEDICO, PENDIENTE);
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class, () -> service.eliminarSolicitud(MEDICO, PENDIENTE));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("CA4 - Un usuario sin permisos de médico no puede gestionar solicitudes")
    class CA4SinPermisos {

        @ParameterizedTest(name = "usuario \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", NO_MEDICO})
        @DisplayName("todas las operaciones lanzan SecurityException y no cambia nada")
        void rechazaATodas(String usuario) {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> service.consultarSolicitudes(usuario)),
                    () -> assertThrows(SecurityException.class, () -> service.consultarSolicitud(usuario, PENDIENTE)),
                    () -> assertThrows(SecurityException.class,
                            () -> service.modificarSolicitud(usuario, cambio(PENDIENTE))),
                    () -> assertThrows(SecurityException.class, () -> service.eliminarSolicitud(usuario, PENDIENTE)),
                    () -> assertEquals(0, repositorio.vecesGuardado),
                    () -> assertEquals(EstadoSolicitud.PENDIENTE, guardada(PENDIENTE).estado()));
        }

        @Test
        @DisplayName("los permisos se comprueban antes que los datos")
        void permisosAntesQueDatos() {
            assertThrows(SecurityException.class, () -> service.modificarSolicitud(NO_MEDICO, null));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Validación de los datos de la modificación")
    class ValidacionModificacion {

        @Test
        @DisplayName("sin datos lanza IllegalArgumentException")
        void sinDatos() {
            assertThrows(IllegalArgumentException.class, () -> service.modificarSolicitud(MEDICO, null));
        }

        @ParameterizedTest(name = "tipo \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("el tipo de prueba es obligatorio")
        void tipoObligatorio(String tipo) {
            assertRechazada(new DatosModificacionSolicitud(PENDIENTE, tipo, "I", "J", Prioridad.URGENTE));
        }

        @ParameterizedTest(name = "indicación \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("la indicación clínica es obligatoria")
        void indicacionObligatoria(String indicacion) {
            assertRechazada(new DatosModificacionSolicitud(PENDIENTE, "RX-TORAX", indicacion, "J", Prioridad.URGENTE));
        }

        @ParameterizedTest(name = "justificación \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("la justificación es obligatoria")
        void justificacionObligatoria(String justificacion) {
            assertRechazada(new DatosModificacionSolicitud(PENDIENTE, "RX-TORAX", "I", justificacion,
                    Prioridad.URGENTE));
        }

        @Test
        @DisplayName("la prioridad es obligatoria")
        void prioridadObligatoria() {
            assertRechazada(new DatosModificacionSolicitud(PENDIENTE, "RX-TORAX", "I", "J", null));
        }

        @Test
        @DisplayName("un tipo de prueba que no está en el catálogo no es válido")
        void tipoFueraDeCatalogo() {
            assertRechazada(new DatosModificacionSolicitud(PENDIENTE, "NO-EXISTE", "I", "J", Prioridad.URGENTE));
        }

        @Test
        @DisplayName("los datos se comprueban antes que el estado")
        void datosAntesQueEstado() {
            assertThrows(IllegalArgumentException.class, () -> service.modificarSolicitud(MEDICO,
                    new DatosModificacionSolicitud(CITADA, "RX-TORAX", "", "J", Prioridad.URGENTE)));
        }

        private void assertRechazada(DatosModificacionSolicitud datos) {
            assertThrows(IllegalArgumentException.class, () -> service.modificarSolicitud(MEDICO, datos));
            assertAll(
                    () -> assertEquals(0, repositorio.vecesGuardado),
                    () -> assertEquals(RX_TORAX.codigo(), guardada(PENDIENTE).codigoTipoPrueba()));
        }
    }

    @Test
    @DisplayName("el constructor rechaza dependencias nulas")
    void constructorRechazaNulos() {
        CatalogoPruebasEnMemoria catalogo = new CatalogoPruebasEnMemoria(List.of(RX_TORAX));
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new GestionSolicitudesServiceImpl(null, catalogo, repositorio)),
                () -> assertThrows(NullPointerException.class,
                        () -> new GestionSolicitudesServiceImpl(controlAcceso, null, repositorio)),
                () -> assertThrows(NullPointerException.class,
                        () -> new GestionSolicitudesServiceImpl(controlAcceso, catalogo, null)));
    }
}
