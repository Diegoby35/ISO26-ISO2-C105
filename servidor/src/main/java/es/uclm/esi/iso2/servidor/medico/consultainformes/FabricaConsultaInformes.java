package es.uclm.esi.iso2.servidor.medico.consultainformes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.informe.EstadoInforme;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.pacs.EstudioImagen;
import es.uclm.esi.iso2.servidor.integracion.pacs.IRisPacs;
import es.uclm.esi.iso2.servidor.integracion.pacs.RisPacsSimulado;
import es.uclm.esi.iso2.servidor.integracion.pacs.SerieImagen;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU19 con las implementaciones en memoria, el RIS/PACS simulado y datos de ejemplo ficticios
 * (D-08, D-13, D-42).
 *
 * <p>Datos de ejemplo, además de los del CU18 si se comparten los repositorios:</p>
 * <ul>
 *   <li>{@link #PRUEBA_CON_IMAGENES}: radiografía de tórax de PAC-1 (a cargo de MED-1) hace cinco días, con el
 *       informe firmado y un estudio de dos series en el PACS.</li>
 *   <li>{@link #PRUEBA_SIN_IMAGENES}: TAC abdominal de PAC-3 (a cargo de MED-1 y MED-2) hace cuarenta días, con dos
 *       versiones firmadas (la segunda corrige la primera) y sin estudio en el PACS.</li>
 *   <li>La mamografía del CU18 ({@code CITA-EJ-7}, de PAC-2) también tiene su estudio en el PACS.</li>
 * </ul>
 */
public final class FabricaConsultaInformes {

    public static final String MEDICO_EJEMPLO = "MED-1";
    public static final String OTRO_MEDICO_EJEMPLO = "MED-2";
    /** Radiografía de tórax de PAC-1, informada y con imágenes en el PACS. */
    public static final String PRUEBA_CON_IMAGENES = "CITA-CU19-1";
    /** TAC abdominal de PAC-3, con dos versiones firmadas y sin imágenes en el PACS. */
    public static final String PRUEBA_SIN_IMAGENES = "CITA-CU19-2";

    private FabricaConsultaInformes() {
    }

    /** Servicio con sus propios repositorios y el reloj del sistema. */
    public static IConsultaInformesService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                new RealizacionRepositoryEnMemoria(), new InformeRepositoryEnMemoria(),
                FabricaGestionPacientes.repositorioDeEjemplo(), Clock.systemDefaultZone(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), new RisPacsSimulado());
    }

    /**
     * Servicio sobre los repositorios compartidos con el CU18 y el CU20 (los informes que se firman allí se ven
     * aquí), con el registro de pacientes del CU23/CU24 y con el RIS/PACS que se indique. Con el simulado se le
     * registran aquí los estudios de ejemplo. Con otro adaptador no se le registra nada: si es el del CU36
     * ({@code RisPacsIntegrado}), quien lo crea registra los estudios con {@link #estudiosDeEjemplo} en el
     * simulado que va detrás (D-50); si fuera un PACS real, los estudios los daría ese sistema.
     */
    public static IConsultaInformesService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                  ISolicitudRepository solicitudes,
                                                                  IRealizacionRepository realizaciones,
                                                                  IInformeRepository informes,
                                                                  IPacienteRepository pacientes, Clock reloj,
                                                                  ICatalogoPruebas catalogo,
                                                                  IRisPacs risPacs) {
        LocalDate hoy = LocalDate.now(reloj);
        radiografiaConImagenes(citas, solicitudes, realizaciones, informes, hoy.minusDays(5));
        tacConDosVersiones(citas, solicitudes, realizaciones, informes, hoy.minusDays(40));
        if (risPacs instanceof RisPacsSimulado simulado) {
            estudiosDeEjemplo(simulado, hoy);
        }
        return new ConsultaInformesServiceImpl(
                new ControlAccesoMedicoEnMemoria(Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)), pacientes, citas,
                solicitudes, realizaciones, informes, catalogo, risPacs);
    }

    /**
     * Estudios del PACS simulado: la radiografía del CU19 y la mamografía del CU18 ({@code CITA-EJ-7}). Es
     * pública para que, cuando el CU19 recibe el adaptador del CU36 ({@code RisPacsIntegrado}) en vez del
     * simulado, la aplicación pueda registrar los mismos estudios en el simulado que hay detrás (D-50).
     */
    public static void estudiosDeEjemplo(RisPacsSimulado risPacs, LocalDate hoy) {
        LocalDate diaRadiografia = hoy.minusDays(5);
        risPacs.registrarEstudio(new EstudioImagen("1.2.826.0.1.3680043.10.1019.1", PRUEBA_CON_IMAGENES, "PAC-1",
                Modalidad.RADIOGRAFIA, diaRadiografia.atTime(9, 40), "Radiografía de tórax PA y lateral",
                List.of(new SerieImagen("1.2.826.0.1.3680043.10.1019.1.1", 1, "Posteroanterior (PA)", 1),
                        new SerieImagen("1.2.826.0.1.3680043.10.1019.1.2", 2, "Lateral", 1))));
        risPacs.registrarEstudio(new EstudioImagen("1.2.826.0.1.3680043.10.1019.3", "CITA-EJ-7", "PAC-2",
                Modalidad.MAMOGRAFIA, hoy.minusDays(2).atTime(12, 5), "Mamografía bilateral de cribado",
                List.of(new SerieImagen("1.2.826.0.1.3680043.10.1019.3.1", 1, "Craneocaudal (CC)", 2),
                        new SerieImagen("1.2.826.0.1.3680043.10.1019.3.2", 2, "Oblicua mediolateral (MLO)", 2))));
    }

    private static void radiografiaConImagenes(ICitaRepository citas, ISolicitudRepository solicitudes,
                                               IRealizacionRepository realizaciones, IInformeRepository informes,
                                               LocalDate dia) {
        LocalDateTime realizada = dia.atTime(9, 40);
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-CU19-1", "PAC-1", MEDICO_EJEMPLO, "RX-TORAX",
                "Tos persistente de tres semanas", "Descartar neumonía", Prioridad.ORDINARIA,
                dia.minusDays(7).atTime(10, 0), EstadoSolicitud.INFORMADA));
        citas.guardar(new Cita(PRUEBA_CON_IMAGENES, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "RX-1",
                dia.atTime(9, 30), EstadoCita.REALIZADA, "SOL-CU19-1"));
        realizaciones.guardar(new RegistroRealizacion(PRUEBA_CON_IMAGENES, "SOL-CU19-1", MEDICO_EJEMPLO, realizada,
                "Sin incidencias", false, false));
        informes.guardar(new Informe("INF-CU19-1", PRUEBA_CON_IMAGENES, "SOL-CU19-1", "PAC-1", 1, null,
                EstadoInforme.FIRMADO, "Campos pulmonares sin condensaciones ni derrame pleural",
                "Radiografía de tórax sin hallazgos patológicos", "Control clínico; repetir si persiste la tos",
                MEDICO_EJEMPLO, dia.atTime(12, 0), dia.atTime(12, 0)));
    }

    private static void tacConDosVersiones(ICitaRepository citas, ISolicitudRepository solicitudes,
                                           IRealizacionRepository realizaciones, IInformeRepository informes,
                                           LocalDate dia) {
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-CU19-2", "PAC-3", OTRO_MEDICO_EJEMPLO, "TAC-ABD",
                "Dolor abdominal difuso", "Valorar patología inflamatoria", Prioridad.PREFERENTE,
                dia.minusDays(5).atTime(11, 0), EstadoSolicitud.INFORMADA));
        citas.guardar(new Cita(PRUEBA_SIN_IMAGENES, "PAC-3", TipoCita.PRUEBA_DIAGNOSTICA, null, "TAC-1",
                dia.atTime(16, 0), EstadoCita.REALIZADA, "SOL-CU19-2"));
        realizaciones.guardar(new RegistroRealizacion(PRUEBA_SIN_IMAGENES, "SOL-CU19-2", OTRO_MEDICO_EJEMPLO,
                dia.atTime(16, 20), "Contraste bien tolerado", true, true));
        informes.guardar(new Informe("INF-CU19-2", PRUEBA_SIN_IMAGENES, "SOL-CU19-2", "PAC-3", 1, null,
                EstadoInforme.FIRMADO, "Engrosamiento de la pared del colon sigmoide",
                "Hallazgos compatibles con diverticulitis", "Valoración por digestivo",
                OTRO_MEDICO_EJEMPLO, dia.plusDays(1).atTime(9, 0), dia.plusDays(1).atTime(9, 0)));
        informes.guardar(new Informe("INF-CU19-3", PRUEBA_SIN_IMAGENES, "SOL-CU19-2", "PAC-3", 2, "INF-CU19-2",
                EstadoInforme.FIRMADO, "Engrosamiento de la pared del colon sigmoide con divertículos",
                "Diverticulitis aguda no complicada", "Valoración por digestivo; control en seis semanas",
                OTRO_MEDICO_EJEMPLO, dia.plusDays(2).atTime(10, 0), dia.plusDays(2).atTime(10, 0)));
    }
}
