package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.medico.informes.DatosInforme;
import es.uclm.esi.iso2.servidor.medico.informes.FabricaCreacionInformes;
import es.uclm.esi.iso2.servidor.medico.informes.ICreacionInformesService;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests del decorador que audita el CU18 (D-22, D-23). Envuelve el servicio real de la fábrica: CITA-EJ-6 es
 * una prueba de PAC-1 (a cargo de MED-1) sin informe y CITA-EJ-7, una de PAC-2 (a cargo de MED-2) con el
 * informe INF-EJ-1 firmado.
 */
@DisplayName("CU18 - Auditoría de los accesos a los informes (CU35)")
class CreacionInformesServiceAuditadoTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDateTime.of(2026, 11, 23, 10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String SIN_INFORME = FabricaCreacionInformes.PRUEBA_SIN_INFORME;
    private static final String FIRMADO = FabricaCreacionInformes.PRUEBA_CON_INFORME_FIRMADO;

    private final AccesoClinicoRepositoryEnMemoria registro = new AccesoClinicoRepositoryEnMemoria();
    private final IAuditoriaClinica auditoria = new AuditoriaClinica(registro, RELOJ);
    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private final InformeRepositoryEnMemoria informes = new InformeRepositoryEnMemoria();
    private ICreacionInformesService real;
    private ICreacionInformesService auditado;

    @BeforeEach
    void preparar() {
        real = FabricaCreacionInformes.crearConDatosDeEjemplo(citas, new SolicitudRepositoryEnMemoria(),
                new RealizacionRepositoryEnMemoria(), informes, RELOJ);
        auditado = new CreacionInformesServiceAuditado(real, auditoria, citas, informes);
    }

    private static DatosInforme datos(String idCita) {
        return new DatosInforme(idCita, "Hallazgos", "Conclusión", "Recomendaciones");
    }

    private List<OperacionClinica> operaciones() {
        return registro.obtenerTodas().stream().map(AccesoClinico::operacion).toList();
    }

    @Test
    @DisplayName("CE: consultar, primer borrador, actualizarlo, firmar y nueva versión se trazan con su operación")
    void cicloCompleto() {
        // Ejecutar
        auditado.consultarPrueba("MED-1", SIN_INFORME);
        auditado.guardarBorrador("MED-1", datos(SIN_INFORME));
        auditado.guardarBorrador("MED-1", datos(SIN_INFORME));
        auditado.firmarInforme("MED-1", SIN_INFORME);
        auditado.crearNuevaVersion("MED-1", SIN_INFORME);
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        String v1 = informes.buscarPorCita(SIN_INFORME).get(0).idInforme();
        String v2 = informes.buscarPorCita(SIN_INFORME).get(1).idInforme();
        assertAll(
                () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.CREAR,
                        OperacionClinica.MODIFICAR, OperacionClinica.MODIFICAR, OperacionClinica.CREAR), operaciones()),
                () -> assertTrue(trazas.stream().allMatch(t -> "CU18".equals(t.casoDeUso())
                        && "MED-1".equals(t.idUsuario()) && "PAC-1".equals(t.idPaciente()) && !t.denegado())),
                // Sin informe todavía, abrir la prueba es leer la cita; lo demás es sobre el informe
                () -> assertEquals(TipoRecursoClinico.CITA, trazas.get(0).recurso()),
                () -> assertEquals(SIN_INFORME, trazas.get(0).idRecurso()),
                () -> assertTrue(trazas.stream().skip(1).allMatch(t -> t.recurso() == TipoRecursoClinico.INFORME)),
                () -> assertEquals(v1, trazas.get(1).idRecurso()),
                () -> assertEquals(v1, trazas.get(3).idRecurso()),
                () -> assertEquals(v2, trazas.get(4).idRecurso()));
    }

    @Test
    @DisplayName("CE: guardar el borrador de la nueva versión de un informe firmado es MODIFICAR de esa versión")
    void borradorDeNuevaVersion() {
        // Preparar
        real.crearNuevaVersion("MED-2", FIRMADO);
        // Ejecutar
        auditado.guardarBorrador("MED-2", datos(FIRMADO));
        // Comprobar
        assertAll(
                () -> assertEquals(List.of(OperacionClinica.MODIFICAR), operaciones()),
                () -> assertEquals(informes.buscarPorCita(FIRMADO).get(1).idInforme(),
                        registro.obtenerTodas().get(0).idRecurso()));
    }

    @Test
    @DisplayName("CE: el decorador no lee ningún informe antes de que el servicio autorice; solo tras una denegación")
    void sinLecturasAntesDeAutorizar() {
        // Preparar: el decorador recibe el mismo repositorio, pero envuelto para contar sus lecturas; el
        // servicio real usa el repositorio sin envolver, así que solo cuentan las lecturas del decorador
        AtomicInteger lecturas = new AtomicInteger();
        IInformeRepository contado = new IInformeRepository() {
            @Override
            public void guardar(Informe informe) {
                informes.guardar(informe);
            }

            @Override
            public Optional<Informe> buscarPorId(String idInforme) {
                lecturas.incrementAndGet();
                return informes.buscarPorId(idInforme);
            }

            @Override
            public List<Informe> buscarPorCita(String idCita) {
                lecturas.incrementAndGet();
                return informes.buscarPorCita(idCita);
            }

            @Override
            public List<Informe> buscarTodos() {
                lecturas.incrementAndGet();
                return informes.buscarTodos();
            }
        };
        ICreacionInformesService decorador = new CreacionInformesServiceAuditado(real, auditoria, citas, contado);
        // Ejecutar
        decorador.consultarPrueba("MED-1", SIN_INFORME);
        decorador.guardarBorrador("MED-1", datos(SIN_INFORME));
        decorador.guardarBorrador("MED-1", datos(SIN_INFORME));
        decorador.firmarInforme("MED-1", SIN_INFORME);
        decorador.crearNuevaVersion("MED-1", SIN_INFORME);
        int lecturasPermitidas = lecturas.get();
        assertThrows(SecurityException.class, () -> decorador.guardarBorrador("MED-2", datos(SIN_INFORME)));
        // Comprobar
        assertAll(
                () -> assertEquals(0, lecturasPermitidas),
                () -> assertEquals(1, lecturas.get()),
                () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.CREAR,
                        OperacionClinica.MODIFICAR, OperacionClinica.MODIFICAR, OperacionClinica.CREAR,
                        OperacionClinica.MODIFICAR), operaciones()),
                () -> assertTrue(registro.obtenerTodas().get(5).denegado()));
    }

    @Test
    @DisplayName("CE: con 8 primeros borradores a la vez se audita exactamente 1 CREAR y 7 MODIFICAR")
    void auditoriaALaVez() throws InterruptedException {
        // Preparar
        ExecutorService ejecutor = Executors.newFixedThreadPool(8);
        CountDownLatch salida = new CountDownLatch(1);
        for (int i = 0; i < 8; i++) {
            ejecutor.execute(() -> {
                try {
                    salida.await();
                    auditado.guardarBorrador("MED-1", datos(SIN_INFORME));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        // Ejecutar
        salida.countDown();
        ejecutor.shutdown();
        assertTrue(ejecutor.awaitTermination(10, TimeUnit.SECONDS));
        // Comprobar
        List<OperacionClinica> operaciones = operaciones();
        assertAll(
                () -> assertEquals(8, operaciones.size()),
                () -> assertEquals(1, operaciones.stream().filter(o -> o == OperacionClinica.CREAR).count()),
                () -> assertEquals(7, operaciones.stream().filter(o -> o == OperacionClinica.MODIFICAR).count()),
                () -> assertEquals(1, informes.buscarPorCita(SIN_INFORME).size()));
    }

    @Test
    @DisplayName("ERR: intentar guardar sobre el borrador de otro médico se audita como MODIFICAR denegado de ese borrador")
    void borradorAjenoDenegado() {
        // Preparar: MED-2 abre una nueva versión en borrador del informe de PAC-2
        real.crearNuevaVersion("MED-2", FIRMADO);
        String borrador = informes.buscarPorCita(FIRMADO).get(1).idInforme();
        // Ejecutar: MED-1 intenta escribir en él (y además no tiene a PAC-2 a su cargo)
        assertThrows(SecurityException.class, () -> auditado.guardarBorrador("MED-1", datos(FIRMADO)));
        // Comprobar
        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertAll(
                () -> assertTrue(traza.denegado()),
                () -> assertEquals(OperacionClinica.MODIFICAR, traza.operacion()),
                () -> assertEquals(borrador, traza.idRecurso()));
    }

    @Test
    @DisplayName("CE: abrir una prueba que ya tiene informe es CONSULTAR ese INFORME")
    void consultarInforme() {
        // Ejecutar
        auditado.consultarPrueba("MED-2", FIRMADO);
        // Comprobar
        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertAll(
                () -> assertEquals(TipoRecursoClinico.INFORME, traza.recurso()),
                () -> assertEquals("INF-EJ-1", traza.idRecurso()),
                () -> assertEquals(OperacionClinica.CONSULTAR, traza.operacion()),
                () -> assertEquals("PAC-2", traza.idPaciente()));
    }

    @Test
    @DisplayName("ERR: un acceso denegado se traza con el paciente y el informe de la prueba, si existen")
    void denegados() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> auditado.consultarPrueba("MED-1", FIRMADO));
        assertThrows(SecurityException.class, () -> auditado.guardarBorrador("ADMVO-1", null));
        assertThrows(SecurityException.class, () -> auditado.firmarInforme("MED-1", "CITA-NO"));
        assertThrows(SecurityException.class, () -> auditado.consultarPrueba("MED-2", SIN_INFORME));
        // Comprobar: la última, sin informe, queda como consulta denegada de la cita
        List<AccesoClinico> trazas = new ArrayList<>(registro.obtenerTodas());
        AccesoClinico cita = trazas.remove(3);
        assertAll(
                () -> assertEquals(TipoRecursoClinico.CITA, cita.recurso()),
                () -> assertEquals(SIN_INFORME, cita.idRecurso()),
                () -> assertEquals("PAC-1", cita.idPaciente()),
                () -> assertTrue(cita.denegado()));
        assertAll(
                () -> assertTrue(trazas.stream().allMatch(AccesoClinico::denegado)),
                () -> assertEquals(java.util.Arrays.asList("PAC-2", null, null),
                        trazas.stream().map(AccesoClinico::idPaciente).toList()),
                () -> assertEquals("INF-EJ-1", trazas.get(0).idRecurso()),
                () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.CREAR,
                        OperacionClinica.MODIFICAR), trazas.stream().map(AccesoClinico::operacion).toList()));
    }

    @Test
    @DisplayName("ERR: los errores de datos o de estado no se trazan y las dependencias son obligatorias")
    void erroresNoSeTrazan() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalStateException.class, () -> auditado.crearNuevaVersion("MED-1", SIN_INFORME)),
                () -> assertThrows(IllegalArgumentException.class, () -> auditado.consultarPrueba("MED-1", " ")),
                () -> assertTrue(registro.obtenerTodas().isEmpty()),
                () -> assertThrows(NullPointerException.class,
                        () -> new CreacionInformesServiceAuditado(null, auditoria, citas, informes)),
                () -> assertThrows(NullPointerException.class,
                        () -> new CreacionInformesServiceAuditado(real, null, citas, informes)),
                () -> assertThrows(NullPointerException.class,
                        () -> new CreacionInformesServiceAuditado(real, auditoria, null, informes)),
                () -> assertThrows(NullPointerException.class,
                        () -> new CreacionInformesServiceAuditado(real, auditoria, citas, null)));
    }
}
