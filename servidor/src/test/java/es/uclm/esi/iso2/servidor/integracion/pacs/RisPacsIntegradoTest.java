package es.uclm.esi.iso2.servidor.integracion.pacs;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.ConexionSistema;
import es.uclm.esi.iso2.servidor.integracion.ConexionesRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.EstadoConexion;
import es.uclm.esi.iso2.servidor.integracion.EstandarIntercambio;
import es.uclm.esi.iso2.servidor.integracion.MonitorIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;
import es.uclm.esi.iso2.servidor.medico.consultainformes.FabricaConsultaInformes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.IConsultaInformesService;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResultadoImagenes;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU36 - Adaptador del RIS/PACS (mismo contrato IRisPacs que el CU19)")
class RisPacsIntegradoTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String CITA = "CITA-1";
    private static final EstudioImagen ESTUDIO = new EstudioImagen("1.2.3", CITA, "PAC-1",
            Modalidad.RADIOGRAFIA, AHORA.minusDays(1), "Tórax",
            List.of(new SerieImagen("1.2.3.1", 1, "PA", 1)));

    private EventoSistemaRepositoryEnMemoria eventos;
    private ConexionesRepositoryEnMemoria conexiones;
    private MonitorIntegraciones monitor;
    private RisPacsSimulado pacs;
    private IRisPacs adaptador;

    @BeforeEach
    void preparar() {
        eventos = new EventoSistemaRepositoryEnMemoria();
        conexiones = new ConexionesRepositoryEnMemoria();
        monitor = new MonitorIntegraciones(new RegistroActividad(eventos, RELOJ), RELOJ);
        pacs = new RisPacsSimulado();
        pacs.registrarEstudio(ESTUDIO);
        adaptador = new RisPacsIntegrado(pacs, conexiones, monitor);
    }

    private void configurarPacs(boolean activa) {
        conexiones.guardar(new ConexionSistema(SistemaHospitalario.RIS_PACS, "https://pacs.hospital.es/dicomweb",
                EstandarIntercambio.DICOM, activa, 10));
    }

    private List<EventoSistema> fallos() {
        return eventos.obtenerTodos().stream().filter(e -> e.tipo() == TipoEventoSistema.FALLO_INTEGRACION).toList();
    }

    @Nested
    @DisplayName("Solo llama al RIS/PACS si la conexión está configurada y activa")
    class Configuracion {

        @Test
        @DisplayName("ERR: sin configurar o desactivada, avisa como si no hubiera conexión y no registra un fallo")
        void noActiva() {
            // Sin configurar
            PacsNoDisponibleException sinConfigurar = assertThrows(PacsNoDisponibleException.class,
                    () -> adaptador.buscarEstudioDePrueba(CITA));
            // Desactivada
            configurarPacs(false);
            PacsNoDisponibleException desactivada = assertThrows(PacsNoDisponibleException.class,
                    () -> adaptador.buscarEstudioDePrueba(CITA));
            assertAll(
                    () -> assertEquals(RisPacsIntegrado.CONEXION_NO_ACTIVA, sinConfigurar.getMessage()),
                    () -> assertEquals(RisPacsIntegrado.CONEXION_NO_ACTIVA, desactivada.getMessage()),
                    () -> assertTrue(monitor.alertas().isEmpty()),
                    () -> assertTrue(fallos().isEmpty()));
        }

        @Test
        @DisplayName("Activa: devuelve lo que da el RIS/PACS y la conexión queda «conectada»")
        void activa() {
            // Preparar
            configurarPacs(true);
            // Ejecutar
            Optional<EstudioImagen> encontrado = adaptador.buscarEstudioDePrueba(CITA);
            Optional<EstudioImagen> otro = adaptador.buscarEstudioDePrueba("CITA-SIN-ESTUDIO");
            // Comprobar
            assertAll(
                    () -> assertSame(ESTUDIO, encontrado.orElseThrow()),
                    () -> assertTrue(otro.isEmpty()),
                    () -> assertEquals(Optional.of(EstadoConexion.CONECTADA),
                            monitor.ultimoResultado(SistemaHospitalario.RIS_PACS)));
        }
    }

    @Nested
    @DisplayName("CA3: pérdida de la conexión con el RIS/PACS")
    class PerdidaDeConexion {

        @Test
        @DisplayName("ERR: si el RIS/PACS no responde, registra la alerta y el fallo y relanza la excepción")
        void noResponde() {
            // Preparar
            configurarPacs(true);
            pacs.setDisponible(false);
            // Ejecutar
            PacsNoDisponibleException ex = assertThrows(PacsNoDisponibleException.class,
                    () -> adaptador.buscarEstudioDePrueba(CITA));
            // Comprobar
            assertAll(
                    () -> assertEquals(RisPacsSimulado.MENSAJE_NO_DISPONIBLE, ex.getMessage()),
                    () -> assertEquals(1, monitor.alertas().size()),
                    () -> assertEquals(SistemaHospitalario.RIS_PACS, monitor.alertas().get(0).sistema()),
                    () -> assertEquals(Optional.of(EstadoConexion.SIN_CONEXION),
                            monitor.ultimoResultado(SistemaHospitalario.RIS_PACS)),
                    () -> assertEquals(1, fallos().size()),
                    () -> assertEquals(EventoSistema.USUARIO_DESCONOCIDO, fallos().get(0).idUsuario()));
        }

        @Test
        @DisplayName("Con el CU19: el informe se sigue viendo con el aviso y el administrador tiene la alerta")
        void integracionConElCu19() {
            // Preparar: el CU19 recibe el adaptador; los estudios de ejemplo van al simulado de detrás
            configurarPacs(true);
            RisPacsSimulado pacsDeEjemplo = new RisPacsSimulado();
            FabricaConsultaInformes.estudiosDeEjemplo(pacsDeEjemplo, LocalDate.now(RELOJ));
            IConsultaInformesService cu19 = FabricaConsultaInformes.crearConDatosDeEjemplo(
                    new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                    new RealizacionRepositoryEnMemoria(), new InformeRepositoryEnMemoria(),
                    FabricaGestionPacientes.repositorioDeEjemplo(), RELOJ, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                    new RisPacsIntegrado(pacsDeEjemplo, conexiones, monitor));
            // Ejecutar
            ResultadoImagenes conConexion = cu19.consultarImagenes(FabricaConsultaInformes.MEDICO_EJEMPLO,
                    FabricaConsultaInformes.PRUEBA_CON_IMAGENES);
            pacsDeEjemplo.setDisponible(false);
            ResultadoImagenes sinConexion = cu19.consultarImagenes(FabricaConsultaInformes.MEDICO_EJEMPLO,
                    FabricaConsultaInformes.PRUEBA_CON_IMAGENES);
            // Comprobar
            assertAll(
                    () -> assertNotNull(conConexion.estudio()),
                    () -> assertNull(sinConexion.estudio()),
                    () -> assertNotNull(sinConexion.aviso()),
                    () -> assertEquals(FabricaConsultaInformes.PRUEBA_CON_IMAGENES, sinConexion.resumen().idCita()),
                    () -> assertEquals(1, monitor.alertas().size()));
        }
    }

    @Test
    @DisplayName("ERR: el adaptador exige sus dependencias")
    void dependenciasObligatorias() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new RisPacsIntegrado(null, conexiones, monitor)),
                () -> assertThrows(NullPointerException.class, () -> new RisPacsIntegrado(pacs, null, monitor)),
                () -> assertThrows(NullPointerException.class, () -> new RisPacsIntegrado(pacs, conexiones, null)));
    }
}
