package es.uclm.esi.iso2.servidor.medico.consultainformes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.pacs.EstudioImagen;
import es.uclm.esi.iso2.servidor.integracion.pacs.IRisPacs;
import es.uclm.esi.iso2.servidor.integracion.pacs.RisPacsSimulado;
import es.uclm.esi.iso2.servidor.integracion.pacs.SerieImagen;
import es.uclm.esi.iso2.servidor.medico.informes.FabricaCreacionInformes;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Tests de los datos de ejemplo del CU19 y de cómo comparte los informes con el CU18. */
@DisplayName("CU19 - Fábrica y datos de ejemplo")
class FabricaConsultaInformesTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 7);
    private static final Clock RELOJ = Clock.fixed(HOY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("Sin parámetros monta un servicio con datos de ejemplo para MED-1")
    void sinParametros() {
        IConsultaInformesService servicio = FabricaConsultaInformes.crearConDatosDeEjemplo();
        List<String> citas = servicio.buscarInformes(FabricaConsultaInformes.MEDICO_EJEMPLO, FiltroInformes.ninguno())
                .stream().map(ResumenInforme::idCita).toList();
        assertEquals(List.of(FabricaConsultaInformes.PRUEBA_CON_IMAGENES, FabricaConsultaInformes.PRUEBA_SIN_IMAGENES),
                citas);
    }

    @Test
    @DisplayName("Con otro adaptador del RIS/PACS (el real del CU36), las imágenes las da ese adaptador")
    void otroAdaptadorDelPacs() {
        EstudioImagen delAdaptador = new EstudioImagen("1.2.3.9", FabricaConsultaInformes.PRUEBA_CON_IMAGENES, "PAC-1",
                Modalidad.RADIOGRAFIA, HOY.atTime(9, 0), "Estudio del adaptador",
                List.of(new SerieImagen("1.2.3.9.1", 1, "PA", 1)));
        IRisPacs adaptador = idCita -> FabricaConsultaInformes.PRUEBA_CON_IMAGENES.equals(idCita)
                ? Optional.of(delAdaptador) : Optional.empty();
        IConsultaInformesService servicio = FabricaConsultaInformes.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                new SolicitudRepositoryEnMemoria(), new RealizacionRepositoryEnMemoria(), new InformeRepositoryEnMemoria(),
                FabricaGestionPacientes.repositorioDeEjemplo(), RELOJ, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                adaptador);
        String medico = FabricaConsultaInformes.MEDICO_EJEMPLO;

        assertEquals(delAdaptador, servicio.consultarImagenes(medico, FabricaConsultaInformes.PRUEBA_CON_IMAGENES).estudio());
        assertFalse(servicio.consultarImagenes(medico, FabricaConsultaInformes.PRUEBA_SIN_IMAGENES).hayEstudio());
    }

    @Test
    @DisplayName("Ejemplos: una prueba con imágenes, otra sin ellas y con dos versiones firmadas")
    void ejemplos() {
        IConsultaInformesService servicio = FabricaConsultaInformes.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                new SolicitudRepositoryEnMemoria(), new RealizacionRepositoryEnMemoria(), new InformeRepositoryEnMemoria(),
                FabricaGestionPacientes.repositorioDeEjemplo(), RELOJ, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                new RisPacsSimulado());
        String medico = FabricaConsultaInformes.MEDICO_EJEMPLO;

        ResultadoImagenes conImagenes = servicio.consultarImagenes(medico, FabricaConsultaInformes.PRUEBA_CON_IMAGENES);
        assertTrue(conImagenes.hayEstudio());
        assertEquals(2, conImagenes.estudio().series().size());
        assertEquals(HOY.minusDays(5), conImagenes.resumen().fechaRealizacion().toLocalDate());

        InformeConsultado tac = servicio.consultarInforme(medico, FabricaConsultaInformes.PRUEBA_SIN_IMAGENES);
        assertEquals(2, tac.informe().version());
        assertEquals(2, tac.versionesFirmadas());
        assertFalse(servicio.consultarImagenes(medico, FabricaConsultaInformes.PRUEBA_SIN_IMAGENES).hayEstudio());
    }

    @Test
    @DisplayName("Con los repositorios del CU18, el informe que firma allí MED-2 se ve aquí con su estudio")
    void comparteConElCu18() {
        ICitaRepository citas = new CitaRepositoryEnMemoria();
        ISolicitudRepository solicitudes = new SolicitudRepositoryEnMemoria();
        IRealizacionRepository realizaciones = new RealizacionRepositoryEnMemoria();
        IInformeRepository informes = new InformeRepositoryEnMemoria();
        IPacienteRepository pacientes = FabricaGestionPacientes.repositorioDeEjemplo();
        FabricaCreacionInformes.crearConDatosDeEjemplo(citas, solicitudes, realizaciones, informes, pacientes, RELOJ,
                CatalogoPruebasEnMemoria.conDatosDeEjemplo());
        IConsultaInformesService servicio = FabricaConsultaInformes.crearConDatosDeEjemplo(citas, solicitudes,
                realizaciones, informes, pacientes, RELOJ, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                new RisPacsSimulado());

        ResultadoImagenes mamografia = servicio.consultarImagenes(FabricaConsultaInformes.OTRO_MEDICO_EJEMPLO,
                FabricaCreacionInformes.PRUEBA_CON_INFORME_FIRMADO);
        assertTrue(mamografia.hayEstudio());
        assertEquals("INF-EJ-1", mamografia.resumen().idInforme());
        assertEquals(List.of(FabricaConsultaInformes.PRUEBA_SIN_IMAGENES),
                servicio.buscarInformes(FabricaConsultaInformes.OTRO_MEDICO_EJEMPLO,
                        new FiltroInformes("PAC-3", null, null, null)).stream().map(ResumenInforme::idCita).toList());
    }
}
