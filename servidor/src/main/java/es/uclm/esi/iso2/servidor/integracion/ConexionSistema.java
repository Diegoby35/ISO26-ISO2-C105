package es.uclm.esi.iso2.servidor.integracion;

import java.util.Objects;

/**
 * Configuración de la conexión con un sistema del hospital (CU36, D-50). La valida el servicio del CU36 antes
 * de guardarla; aquí solo se exige que estén los datos.
 *
 * @param sistema              sistema al que se conecta
 * @param direccion            URL https del servicio del hospital
 * @param estandar             estándar de intercambio, uno de los que admite el sistema
 * @param activa               si la aplicación usa esta conexión; desactivada, no se intenta conectar
 * @param tiempoEsperaSegundos cuánto se espera la respuesta antes de dar el sistema por caído
 */
public record ConexionSistema(SistemaHospitalario sistema, String direccion, EstandarIntercambio estandar,
                              boolean activa, int tiempoEsperaSegundos) {

    public ConexionSistema {
        Objects.requireNonNull(sistema, "El sistema es obligatorio");
        Objects.requireNonNull(direccion, "La dirección es obligatoria");
        Objects.requireNonNull(estandar, "El estándar es obligatorio");
    }
}
