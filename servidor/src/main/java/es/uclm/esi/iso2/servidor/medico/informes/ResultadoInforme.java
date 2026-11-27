package es.uclm.esi.iso2.servidor.medico.informes;

import java.time.LocalDateTime;
import java.util.List;

import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

/**
 * Prueba realizada tal y como la ve el médico que la informa en el CU18: qué se hizo y todas las versiones
 * de su informe. Solo se devuelve a un médico que tiene al paciente a su cargo (D-05, D-11).
 *
 * @param idCita           cita de la prueba
 * @param idPaciente       paciente de la prueba
 * @param fechaHoraCita    fecha y hora de la cita
 * @param codigoTipoPrueba código del tipo de prueba
 * @param nombreTipoPrueba nombre del tipo de prueba en el catálogo
 * @param realizacion      lo que registró el médico al realizarla (CU20)
 * @param estadoSolicitud  estado de la solicitud: REALIZADA o, si ya hay un informe firmado, INFORMADA
 * @param versiones        versiones del informe que puede ver este médico, de la más antigua a la más
 *                         reciente: todas las firmadas y su propio borrador; vacía si no hay
 * @param autorBorradorAjeno médico que redacta un borrador que este médico no puede ver ni tocar (D-23);
 *                         null si no lo hay
 * @param versionCreada    si la operación acaba de crear una versión del informe (el primer borrador o una
 *                         nueva versión); false al consultar, al actualizar un borrador o al firmarlo
 */
public record ResultadoInforme(
        String idCita,
        String idPaciente,
        LocalDateTime fechaHoraCita,
        String codigoTipoPrueba,
        String nombreTipoPrueba,
        RegistroRealizacion realizacion,
        EstadoSolicitud estadoSolicitud,
        List<Informe> versiones,
        String autorBorradorAjeno,
        boolean versionCreada) {

    public ResultadoInforme {
        versiones = List.copyOf(versiones);
    }

    /** La prueba sin borrador de otro médico, tal y como se consulta. */
    public ResultadoInforme(String idCita, String idPaciente, LocalDateTime fechaHoraCita, String codigoTipoPrueba,
                            String nombreTipoPrueba, RegistroRealizacion realizacion,
                            EstadoSolicitud estadoSolicitud, List<Informe> versiones) {
        this(idCita, idPaciente, fechaHoraCita, codigoTipoPrueba, nombreTipoPrueba, realizacion, estadoSolicitud,
                versiones, null, false);
    }

    /** Si otro médico está redactando un borrador: entonces este médico no puede escribir ni crear versiones. */
    public boolean hayBorradorAjeno() {
        return autorBorradorAjeno != null;
    }

    /** La versión más reciente que puede ver este médico; null si no hay ninguna. */
    public Informe actual() {
        return versiones.isEmpty() ? null : versiones.get(versiones.size() - 1);
    }

    /**
     * El informe que vale: la última versión firmada, aunque haya una nueva versión en borrador para
     * corregirlo. Es lo único que deben mostrar o notificar el CU19 y el CU06 (D-23). Null si no hay ninguna.
     */
    public Informe vigente() {
        for (int i = versiones.size() - 1; i >= 0; i--) {
            if (versiones.get(i).firmado()) {
                return versiones.get(i);
            }
        }
        return null;
    }

    /**
     * Si el médico puede escribir: aún no hay informe o la versión actual es su borrador, y ningún otro médico
     * tiene un borrador en curso.
     */
    public boolean editable() {
        return !hayBorradorAjeno() && (actual() == null || !actual().firmado());
    }

    /**
     * Si se puede crear una nueva versión: la actual está firmada y nadie tiene un borrador en curso (lo decide
     * el servidor, no el cliente).
     */
    public boolean versionable() {
        return !hayBorradorAjeno() && actual() != null && actual().firmado();
    }
}
