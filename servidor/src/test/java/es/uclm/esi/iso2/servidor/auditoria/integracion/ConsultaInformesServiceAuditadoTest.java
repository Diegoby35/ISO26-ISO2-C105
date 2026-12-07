package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.pacs.RisPacsSimulado;
import es.uclm.esi.iso2.servidor.medico.consultainformes.FabricaConsultaInformes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.FiltroInformes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.IConsultaInformesService;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests del decorador que audita el CU19 (D-22, D-40). Envuelve el servicio real de la fábrica: CITA-CU19-1 es
 * una radiografía de PAC-1 (a cargo de MED-1) con imágenes y CITA-CU19-2, un TAC de PAC-3 (a cargo de los dos) sin
 * imágenes.
 */
@DisplayName("CU19 - Auditoría de los accesos a informes e imágenes (CU35)")
class ConsultaInformesServiceAuditadoTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 7).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String CON_IMAGENES = FabricaConsultaInformes.PRUEBA_CON_IMAGENES;
    private static final String SIN_IMAGENES = FabricaConsultaInformes.PRUEBA_SIN_IMAGENES;

    private final AccesoClinicoRepositoryEnMemoria registro = new AccesoClinicoRepositoryEnMemoria();
    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private final RisPacsSimulado risPacs = new RisPacsSimulado();
    private IConsultaInformesService auditado;

    @BeforeEach
    void preparar() {
        IConsultaInformesService real = FabricaConsultaInformes.crearConDatosDeEjemplo(citas,
                new SolicitudRepositoryEnMemoria(), new RealizacionRepositoryEnMemoria(), new InformeRepositoryEnMemoria(),
                FabricaGestionPacientes.repositorioDeEjemplo(), RELOJ, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                risPacs);
        auditado = new ConsultaInformesServiceAuditado(real, new AuditoriaClinica(registro, RELOJ), citas);
    }

    private AccesoClinico unica() {
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertEquals(1, trazas.size());
        return trazas.get(0);
    }

    private static void comprobar(AccesoClinico traza, String usuario, String paciente, TipoRecursoClinico recurso,
                                  String idRecurso, ResultadoAcceso resultado) {
        assertEquals(Arrays.asList("CU19", usuario, paciente, recurso, idRecurso, OperacionClinica.CONSULTAR, resultado),
                Arrays.asList(traza.casoDeUso(), traza.idUsuario(), traza.idPaciente(), traza.recurso(),
                        traza.idRecurso(), traza.operacion(), traza.resultado()));
    }

    @Test
    @DisplayName("Buscar deja una traza CONSULTAR del INFORME por cada informe devuelto")
    void buscar() {
        auditado.buscarInformes("MED-1", FiltroInformes.ninguno());
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertEquals(2, trazas.size());
        comprobar(trazas.get(0), "MED-1", "PAC-1", TipoRecursoClinico.INFORME, "INF-CU19-1", ResultadoAcceso.PERMITIDO);
        comprobar(trazas.get(1), "MED-1", "PAC-3", TipoRecursoClinico.INFORME, "INF-CU19-3", ResultadoAcceso.PERMITIDO);
    }

    @Test
    @DisplayName("Una búsqueda sin resultados no deja trazas")
    void buscarSinResultados() {
        auditado.buscarInformes("MED-1", new FiltroInformes(null, LocalDate.of(2030, 1, 1), null, null));
        assertTrue(registro.obtenerTodas().isEmpty());
    }

    @Test
    @DisplayName("Buscar los informes de un paciente ajeno queda DENEGADO sobre ese paciente")
    void buscarDenegado() {
        assertThrows(SecurityException.class,
                () -> auditado.buscarInformes("MED-1", new FiltroInformes("PAC-2", null, null, null)));
        comprobar(unica(), "MED-1", "PAC-2", TipoRecursoClinico.INFORME, null, ResultadoAcceso.DENEGADO);
    }

    @Test
    @DisplayName("Abrir un informe se traza sobre su versión vigente")
    void abrir() {
        auditado.consultarInforme("MED-1", SIN_IMAGENES);
        comprobar(unica(), "MED-1", "PAC-3", TipoRecursoClinico.INFORME, "INF-CU19-3", ResultadoAcceso.PERMITIDO);
    }

    @Test
    @DisplayName("Abrir la prueba de un paciente ajeno queda DENEGADO sobre la cita y su paciente")
    void abrirDenegado() {
        assertThrows(SecurityException.class, () -> auditado.consultarInforme("MED-2", " " + CON_IMAGENES + " "));
        comprobar(unica(), "MED-2", "PAC-1", TipoRecursoClinico.CITA, CON_IMAGENES, ResultadoAcceso.DENEGADO);
    }

    @Test
    @DisplayName("Ver las imágenes se traza sobre el ESTUDIO_IMAGEN con su UID")
    void imagenes() {
        auditado.consultarImagenes("MED-1", CON_IMAGENES);
        comprobar(unica(), "MED-1", "PAC-1", TipoRecursoClinico.ESTUDIO_IMAGEN, "1.2.826.0.1.3680043.10.1019.1",
                ResultadoAcceso.PERMITIDO);
    }

    @Test
    @DisplayName("Si el PACS no tiene el estudio o no responde, no se ve nada y no se traza")
    void imagenesSinEstudio() {
        auditado.consultarImagenes("MED-1", SIN_IMAGENES);
        risPacs.setDisponible(false);
        auditado.consultarImagenes("MED-1", CON_IMAGENES);
        assertTrue(registro.obtenerTodas().isEmpty());
    }

    @Test
    @DisplayName("Ver las imágenes de una prueba ajena o inexistente queda DENEGADO")
    void imagenesDenegado() {
        assertThrows(SecurityException.class, () -> auditado.consultarImagenes("MED-9", "NO-EXISTE"));
        comprobar(unica(), "MED-9", null, TipoRecursoClinico.CITA, "NO-EXISTE", ResultadoAcceso.DENEGADO);
    }

    @Test
    @DisplayName("Los errores de datos no se trazan y el catálogo no es un dato clínico")
    void sinTraza() {
        assertThrows(IllegalArgumentException.class, () -> auditado.consultarInforme("MED-1", " "));
        assertEquals(CatalogoPruebasEnMemoria.conDatosDeEjemplo().listarTipos(), auditado.tiposDePrueba());
        assertTrue(registro.obtenerTodas().isEmpty());
    }
}
