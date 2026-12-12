package es.uclm.esi.iso2.servidor.administrador.integraciones;

import java.util.List;

import es.uclm.esi.iso2.servidor.integracion.AlertaIntegracion;

/**
 * Todo lo que necesita la pantalla del administrador tras cada operación del CU36.
 *
 * @param sistemas un elemento por cada sistema del hospital, en el orden de {@code SistemaHospitalario}
 * @param alertas  alertas de fallo, de la más reciente a la más antigua
 * @param aviso    confirmación de lo que se acaba de hacer; null en una consulta
 */
public record ResultadoIntegraciones(List<EstadoIntegracion> sistemas, List<AlertaIntegracion> alertas, String aviso) {

    public ResultadoIntegraciones {
        sistemas = List.copyOf(sistemas);
        alertas = List.copyOf(alertas);
    }
}
