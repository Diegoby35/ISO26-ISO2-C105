package es.uclm.esi.iso2.servidor.medico.estadisticas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Estadísticas del CU22 (D-51). Son datos agregados: no llevan identificadores de pacientes, citas ni
 * solicitudes, ni contenido clínico (indicaciones, justificaciones u observaciones).
 *
 * @param desde            inicio del periodo (fecha de la solicitud), incluido
 * @param hasta            fin del periodo, incluido
 * @param codigoTipoPrueba filtro de tipo de prueba aplicado; null si son todos
 * @param prioridad        filtro de prioridad aplicado; null si son todas
 * @param generadoEn       momento del cálculo
 * @param solicitudes      cuántas solicitudes hay en cada estado
 * @param esperas          tiempos de espera por prioridad, en el orden URGENTE, PREFERENTE, ORDINARIA
 * @param usoRecursos      uso de cada tipo de prueba (y su modalidad), de más a menos solicitado
 * @param adherencia       adherencia al seguimiento de sus prescripciones activas (CU12)
 */
public record ResultadoEstadisticasSolicitudes(LocalDate desde, LocalDate hasta, String codigoTipoPrueba,
                                               Prioridad prioridad, LocalDateTime generadoEn,
                                               ResumenSolicitudes solicitudes, List<EsperaPorPrioridad> esperas,
                                               List<UsoTipoPrueba> usoRecursos, ResumenAdherencia adherencia) {

    public ResultadoEstadisticasSolicitudes {
        esperas = List.copyOf(esperas);
        usoRecursos = List.copyOf(usoRecursos);
    }

    /** Solicitudes del periodo según su estado actual. */
    public record ResumenSolicitudes(int pendientes, int citadas, int realizadas, int informadas, int canceladas) {

        public int total() {
            return pendientes + citadas + realizadas + informadas + canceladas;
        }
    }

    /**
     * Tiempos de espera de las solicitudes de una prioridad, en días naturales. Las medias valen 0 cuando no hay
     * ninguna solicitud que contar (el contador correspondiente es 0).
     *
     * @param solicitudes                todas las de esa prioridad
     * @param citadas                    las que tienen una cita no cancelada
     * @param diasMediosHastaCita        de la solicitud a la fecha de su cita
     * @param realizadas                 las que tienen la prueba realizada
     * @param diasMediosHastaRealizacion de la solicitud a la realización de la prueba (CU20)
     * @param sinCitar                   las pendientes que aún no tienen cita
     * @param diasMediosSinCitar         días que llevan esperando hasta hoy
     * @param diasMaximosSinCitar        la que más lleva esperando
     */
    public record EsperaPorPrioridad(Prioridad prioridad, int solicitudes, int citadas, double diasMediosHastaCita,
                                     int realizadas, double diasMediosHastaRealizacion, int sinCitar,
                                     double diasMediosSinCitar, long diasMaximosSinCitar) {
    }

    /**
     * Uso de un tipo de prueba (recurso técnico). Si el tipo ya no está en el catálogo, el nombre es su código y
     * la modalidad es null.
     */
    public record UsoTipoPrueba(String codigoTipoPrueba, String nombre, Modalidad modalidad, int solicitadas,
                                int realizadas, int canceladas) {
    }

    /**
     * Adherencia al seguimiento: revisiones previstas de sus prescripciones activas que vencen en el periodo
     * (hasta hoy) y cuántas se han cumplido con una prueba realizada del mismo tipo.
     */
    public record ResumenAdherencia(int prescripcionesActivas, int revisionesVencidas, int revisionesCumplidas) {

        public int revisionesSinCumplir() {
            return revisionesVencidas - revisionesCumplidas;
        }

        /** Porcentaje de revisiones cumplidas; 0 si no venció ninguna. */
        public double porcentajeAdherencia() {
            return revisionesVencidas == 0 ? 0 : 100.0 * revisionesCumplidas / revisionesVencidas;
        }
    }
}
