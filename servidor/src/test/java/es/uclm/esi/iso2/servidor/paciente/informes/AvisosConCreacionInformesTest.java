package es.uclm.esi.iso2.servidor.paciente.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.medico.informes.DatosInforme;
import es.uclm.esi.iso2.servidor.medico.informes.FabricaCreacionInformes;
import es.uclm.esi.iso2.servidor.medico.informes.ICreacionInformesService;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;
import es.uclm.esi.iso2.servidor.paciente.historial.IHistorialPruebasService;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoDetallePrueba;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Integración del CU06 con el CU18 (el médico firma el informe) y el CU07 (el paciente lo abre desde el aviso),
 * sobre los mismos repositorios, como en {@code AplicacionClienteWeb}.
 */
@DisplayName("CU06 - Integración con la creación de informes (CU18) y el historial del paciente (CU07)")
class AvisosConCreacionInformesTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Clock RELOJ = Clock.fixed(LocalDateTime.of(2026, 12, 10, 9, 0).atZone(ZONA).toInstant(), ZONA);
    private static final String MEDICO = FabricaCreacionInformes.MEDICO_EJEMPLO;
    private static final String PRUEBA = FabricaCreacionInformes.PRUEBA_SIN_INFORME;

    private ICreacionInformesService creacion;
    private IHistorialPruebasService historial;
    private IAvisosInformesService avisos;

    @BeforeEach
    void setUp() {
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();
        RealizacionRepositoryEnMemoria realizaciones = new RealizacionRepositoryEnMemoria();
        InformeRepositoryEnMemoria informes = new InformeRepositoryEnMemoria();
        IPacienteRepository pacientes = FabricaGestionPacientes.repositorioDeEjemplo();
        ICatalogoPruebas catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        creacion = FabricaCreacionInformes.crearConDatosDeEjemplo(citas, solicitudes, realizaciones, informes,
                pacientes, RELOJ, catalogo);
        historial = FabricaHistorialPruebas.crearConDatosDeEjemplo(citas, solicitudes, realizaciones, informes,
                pacientes, catalogo, RELOJ);
        avisos = FabricaAvisosInformes.crear(informes, solicitudes, catalogo, pacientes, RELOJ);
        // Los informes ya firmados de los datos de ejemplo se avisan en la primera pasada
        avisos.procesarInformesDisponibles(CanalNotificacion.APP_MOVIL);
    }

    private ResultadoProcesamientoAvisos procesar() {
        return avisos.procesarInformesDisponibles(CanalNotificacion.APP_MOVIL);
    }

    @Test
    @DisplayName("el borrador del CU18 no avisa; al firmarlo, el paciente recibe el aviso y abre el informe en el CU07")
    void firmarYAbrirDesdeElAviso() {
        // Preparar
        creacion.guardarBorrador(MEDICO, new DatosInforme(PRUEBA, "Vesícula sin litiasis", "Normal", "Ninguna"));
        ResultadoProcesamientoAvisos conBorrador = procesar();
        creacion.firmarInforme(MEDICO, PRUEBA);
        // Ejecutar
        ResultadoProcesamientoAvisos alFirmar = procesar();
        ResultadoAvisoInforme aviso = avisos.consultarAvisos("PAC-1").get(0);
        ResultadoDetallePrueba detalle = historial.consultarPrueba("PAC-1", aviso.idCita());
        // Comprobar
        assertAll(
                () -> assertTrue(conBorrador.avisosEnviados().isEmpty()),
                () -> assertEquals(1, alFirmar.avisosEnviados().size()),
                () -> assertEquals(PRUEBA, aviso.idCita()),
                () -> assertEquals("Ecografía abdominal", aviso.nombrePrueba()),
                () -> assertTrue(detalle.informeDisponible()),
                () -> assertEquals(aviso.idInforme(), detalle.idInforme()));
    }

    @Test
    @DisplayName("una nueva versión firmada en el CU18 llega como aviso de informe actualizado")
    void nuevaVersion() {
        // Preparar
        String prueba = FabricaCreacionInformes.PRUEBA_CON_INFORME_FIRMADO;
        creacion.crearNuevaVersion(FabricaCreacionInformes.OTRO_MEDICO_EJEMPLO, prueba);
        creacion.guardarBorrador(FabricaCreacionInformes.OTRO_MEDICO_EJEMPLO,
                new DatosInforme(prueba, "Corregido", "BI-RADS 1", "Cribado en dos años"));
        creacion.firmarInforme(FabricaCreacionInformes.OTRO_MEDICO_EJEMPLO, prueba);
        // Ejecutar
        procesar();
        List<ResultadoAvisoInforme> lista = avisos.consultarAvisos("PAC-2");
        // Comprobar
        assertAll(
                () -> assertEquals(2, lista.size()),
                () -> assertEquals(1, lista.stream().filter(ResultadoAvisoInforme::actualizacion).count()),
                () -> assertEquals("Mamografía", lista.get(0).nombrePrueba()));
    }
}
