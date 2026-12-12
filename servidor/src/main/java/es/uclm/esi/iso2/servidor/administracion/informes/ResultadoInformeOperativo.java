package es.uclm.esi.iso2.servidor.administracion.informes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Informe operativo del CU31 (D-46). Todos los datos son operativos: números, médicos, salas y fechas. No lleva
 * identificadores de pacientes, de citas ni de solicitudes, ni la descripción de las incidencias, ni contenido
 * de informes (CA4).
 *
 * @param desde            primer día del periodo
 * @param hasta            último día del periodo
 * @param idMedico         filtro de médico aplicado, o null
 * @param codigoTipoPrueba filtro de tipo de prueba aplicado, o null
 * @param generadoEn       cuándo se generó
 * @param citas            citas del periodo: pendientes, atendidas y canceladas (CA2)
 * @param cargaMedicos     carga de trabajo de cada médico en el periodo (CA1), de más a menos carga
 * @param ocupacion        ocupación de las agendas de realización del periodo, por fecha y sala
 * @param cancelaciones    canceladas del periodo según quién las canceló
 * @param esperas          situación actual de la lista de espera y de las solicitudes sin citar
 * @param incidencias      incidencias de las pruebas del periodo, sin descripción ni paciente
 */
public record ResultadoInformeOperativo(
        LocalDate desde,
        LocalDate hasta,
        String idMedico,
        String codigoTipoPrueba,
        LocalDateTime generadoEn,
        ResumenCitas citas,
        List<CargaMedico> cargaMedicos,
        List<OcupacionAgenda> ocupacion,
        ResumenCancelaciones cancelaciones,
        ResumenEsperas esperas,
        List<IncidenciaOperativa> incidencias) {

    public ResultadoInformeOperativo {
        Objects.requireNonNull(desde);
        Objects.requireNonNull(hasta);
        Objects.requireNonNull(generadoEn);
        Objects.requireNonNull(citas);
        cargaMedicos = List.copyOf(cargaMedicos);
        ocupacion = List.copyOf(ocupacion);
        Objects.requireNonNull(cancelaciones);
        Objects.requireNonNull(esperas);
        incidencias = List.copyOf(incidencias);
    }

    /**
     * Citas del periodo según su estado (CA2).
     *
     * @param pendientes programadas o reprogramadas
     * @param atendidas  realizadas
     * @param canceladas canceladas
     */
    public record ResumenCitas(int pendientes, int atendidas, int canceladas) {

        public int total() {
            return pendientes + atendidas + canceladas;
        }

        /** Canceladas entre atendidas más canceladas, en %, con un decimal; 0 si no hay ninguna. */
        public double porcentajeCancelacion() {
            return porcentaje(canceladas, atendidas + canceladas);
        }
    }

    /**
     * Carga de trabajo de un médico en el periodo (CA1).
     *
     * @param idMedico             médico
     * @param consultasPendientes  consultas programadas o reprogramadas
     * @param consultasAtendidas   consultas realizadas
     * @param consultasCanceladas  consultas canceladas
     * @param pruebasRealizadas    pruebas que registró como realizadas (CU20)
     */
    public record CargaMedico(String idMedico, int consultasPendientes, int consultasAtendidas,
                              int consultasCanceladas, int pruebasRealizadas) {

        public CargaMedico {
            Objects.requireNonNull(idMedico);
        }

        /** Trabajo hecho o por hacer: consultas pendientes y atendidas más pruebas realizadas (sin canceladas). */
        public int carga() {
            return consultasPendientes + consultasAtendidas + pruebasRealizadas;
        }
    }

    /**
     * Ocupación de una agenda de realización (CU16) en su día.
     *
     * @param idAgenda       agenda
     * @param idSalaOEquipo  sala o equipo
     * @param modalidad      modalidad de la agenda
     * @param idMedicoResponsable médico responsable de la agenda
     * @param fecha          día de la agenda
     * @param huecos         huecos totales
     * @param bloqueados     huecos bloqueados por el médico
     * @param ocupados       huecos con una cita activa o realizada
     */
    public record OcupacionAgenda(String idAgenda, String idSalaOEquipo, Modalidad modalidad,
                                  String idMedicoResponsable, LocalDate fecha, int huecos, int bloqueados,
                                  int ocupados) {

        public OcupacionAgenda {
            Objects.requireNonNull(idAgenda);
            Objects.requireNonNull(fecha);
        }

        /** Huecos que se podrían citar todavía. */
        public int libres() {
            return Math.max(0, huecos - bloqueados - ocupados);
        }

        /** Ocupados entre huecos disponibles (no bloqueados), en %, con un decimal. */
        public double porcentajeOcupacion() {
            return porcentaje(ocupados, huecos - bloqueados);
        }
    }

    /**
     * Canceladas del periodo según quién las canceló.
     *
     * @param porPaciente       canceladas por el paciente (CU04)
     * @param porAdministrativo canceladas por el administrativo (CU26)
     * @param sinRegistro       canceladas sin registro de cancelación (datos anteriores al CU26)
     */
    public record ResumenCancelaciones(int porPaciente, int porAdministrativo, int sinRegistro) {

        public int total() {
            return porPaciente + porAdministrativo + sinRegistro;
        }
    }

    /**
     * Situación actual de las esperas (no depende del periodo, sí del filtro de tipo de prueba).
     *
     * @param enListaDeEspera        entradas activas de la lista de espera (CU28)
     * @param diasMediosEnLista      días medios que llevan esperando, con un decimal
     * @param diasMaximosEnLista     espera más larga, en días
     * @param enListaPorPrioridad    entradas activas por prioridad
     * @param solicitudesSinCitar    solicitudes pendientes de citar
     * @param diasMediosSinCitar     días medios desde que se pidieron, con un decimal
     */
    public record ResumenEsperas(int enListaDeEspera, double diasMediosEnLista, long diasMaximosEnLista,
                                 Map<Prioridad, Integer> enListaPorPrioridad, int solicitudesSinCitar,
                                 double diasMediosSinCitar) {

        public ResumenEsperas {
            enListaPorPrioridad = Map.copyOf(enListaPorPrioridad);
        }
    }

    /**
     * Incidencia de una prueba vista por admisión (D-35, D-46): cuándo, dónde, de qué tipo y cómo de grave. Sin
     * descripción (puede llevar datos clínicos), sin paciente y sin cita.
     *
     * @param fechaRegistro cuándo se registró
     * @param idSalaOEquipo sala o equipo de la prueba
     * @param tipo          técnica, clínica o del paciente
     * @param gravedad      leve, moderada, grave o crítica
     */
    public record IncidenciaOperativa(LocalDateTime fechaRegistro, String idSalaOEquipo, TipoIncidencia tipo,
                                      GravedadIncidencia gravedad) {
    }

    static double porcentaje(int parte, int total) {
        return total <= 0 ? 0.0 : Math.round(parte * 1000.0 / total) / 10.0;
    }
}
