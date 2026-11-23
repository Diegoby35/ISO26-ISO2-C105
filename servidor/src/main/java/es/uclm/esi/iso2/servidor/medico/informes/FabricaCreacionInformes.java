package es.uclm.esi.iso2.servidor.medico.informes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.informe.EstadoInforme;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU18 con las implementaciones en memoria y datos de ejemplo ficticios (D-08). Es el
 * punto de entrada de los clientes mientras la comunicación sea simulada (D-13).
 *
 * <p>Los datos de ejemplo son dos pruebas realizadas hace dos días: una ecografía de PAC-1 todavía sin informe
 * y una mamografía de PAC-2 con el informe ya firmado, para ver cómo se crea una nueva versión. Los pacientes
 * están a cargo de los mismos médicos que en el CU11.
 */
public final class FabricaCreacionInformes {

    public static final String MEDICO_EJEMPLO = "MED-1";
    public static final String OTRO_MEDICO_EJEMPLO = "MED-2";
    /** Ecografía abdominal de PAC-1 (a cargo de MED-1), realizada y sin informe. */
    public static final String PRUEBA_SIN_INFORME = "CITA-EJ-6";
    /** Mamografía de PAC-2 (a cargo de MED-2), con el informe firmado. */
    public static final String PRUEBA_CON_INFORME_FIRMADO = "CITA-EJ-7";

    private FabricaCreacionInformes() {
    }

    public static ICreacionInformesService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                new RealizacionRepositoryEnMemoria(), new InformeRepositoryEnMemoria(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe los repositorios y el reloj, para compartir las citas, solicitudes y realizaciones
     * con los demás casos de uso (y los informes con el CU19 y el CU06), y para probarla con una fecha fija.
     */
    public static ICreacionInformesService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                  ISolicitudRepository solicitudes,
                                                                  IRealizacionRepository realizaciones,
                                                                  IInformeRepository informes, Clock reloj) {
        return crearConDatosDeEjemplo(citas, solicitudes, realizaciones, informes, registroPacientesDeEjemplo(),
                reloj);
    }

    /**
     * Variante que además recibe el registro de pacientes, para compartirlo con el CU11 y el CU23 cuando la
     * ficha de pacientes esté integrada (D-11).
     */
    public static ICreacionInformesService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                  ISolicitudRepository solicitudes,
                                                                  IRealizacionRepository realizaciones,
                                                                  IInformeRepository informes,
                                                                  IRegistroPacientes registroPacientes,
                                                                  Clock reloj) {
        return crearConDatosDeEjemplo(citas, solicitudes, realizaciones, informes, registroPacientes, reloj,
                CatalogoPruebasEnMemoria.conDatosDeEjemplo());
    }

    /** Variante que además recibe el catálogo que configura el administrador (CU32, D-25). */
    public static ICreacionInformesService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                  ISolicitudRepository solicitudes,
                                                                  IRealizacionRepository realizaciones,
                                                                  IInformeRepository informes,
                                                                  IRegistroPacientes registroPacientes,
                                                                  Clock reloj, ICatalogoPruebas catalogo) {
        LocalDate haceDosDias = LocalDate.now(reloj).minusDays(2);
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-7", "PAC-1", MEDICO_EJEMPLO, "ECO-ABD",
                "Dolor en hipocondrio derecho", "Valorar litiasis biliar", Prioridad.ORDINARIA,
                haceDosDias.minusDays(10).atTime(9, 0), EstadoSolicitud.REALIZADA));
        citas.guardar(new Cita(PRUEBA_SIN_INFORME, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "ECO-1",
                haceDosDias.atTime(11, 0), EstadoCita.REALIZADA, "SOL-EJ-7"));
        realizaciones.guardar(new RegistroRealizacion(PRUEBA_SIN_INFORME, "SOL-EJ-7", MEDICO_EJEMPLO,
                haceDosDias.atTime(11, 15), "Sin incidencias", false, false));

        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-8", "PAC-2", OTRO_MEDICO_EJEMPLO, "MAMO",
                "Cribado", "Programa de detección precoz", Prioridad.ORDINARIA,
                haceDosDias.minusDays(20).atTime(10, 0), EstadoSolicitud.INFORMADA));
        citas.guardar(new Cita(PRUEBA_CON_INFORME_FIRMADO, "PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "MAMO-1",
                haceDosDias.atTime(12, 0), EstadoCita.REALIZADA, "SOL-EJ-8"));
        realizaciones.guardar(new RegistroRealizacion(PRUEBA_CON_INFORME_FIRMADO, "SOL-EJ-8", OTRO_MEDICO_EJEMPLO,
                haceDosDias.atTime(12, 10), null, false, false));
        informes.guardar(new Informe("INF-EJ-1", PRUEBA_CON_INFORME_FIRMADO, "SOL-EJ-8", "PAC-2", 1, null,
                EstadoInforme.FIRMADO, "Mamas de densidad heterogénea, sin nódulos ni microcalcificaciones",
                "BI-RADS 1: estudio negativo", "Seguir en el programa de cribado: nueva mamografía en dos años",
                OTRO_MEDICO_EJEMPLO, haceDosDias.atTime(13, 0), haceDosDias.atTime(13, 0)));

        return new CreacionInformesServiceImpl(
                new ControlAccesoMedicoEnMemoria(Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)), registroPacientes,
                citas, solicitudes, catalogo, realizaciones, informes, reloj);
    }

    /** Los mismos pacientes y médicos a cargo que en el CU11 (D-11). */
    public static IRegistroPacientes registroPacientesDeEjemplo() {
        return new RegistroPacientesEnMemoria(Map.of(
                "PAC-1", Set.of(MEDICO_EJEMPLO),
                "PAC-2", Set.of(OTRO_MEDICO_EJEMPLO),
                "PAC-3", Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)));
    }
}
