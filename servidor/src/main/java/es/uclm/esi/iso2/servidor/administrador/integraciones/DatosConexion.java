package es.uclm.esi.iso2.servidor.administrador.integraciones;

import es.uclm.esi.iso2.servidor.integracion.EstandarIntercambio;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;

/**
 * Conexión que el administrador quiere guardar (CU36). La valida el servidor.
 *
 * @param sistema              sistema del hospital
 * @param direccion            URL https del servicio
 * @param estandar             estándar de intercambio
 * @param activa               si la aplicación debe usar la conexión
 * @param tiempoEsperaSegundos tiempo de espera, de {@value IntegracionesServiceImpl#MIN_TIEMPO_ESPERA} a
 *                             {@value IntegracionesServiceImpl#MAX_TIEMPO_ESPERA} segundos
 */
public record DatosConexion(SistemaHospitalario sistema, String direccion, EstandarIntercambio estandar,
                            boolean activa, int tiempoEsperaSegundos) {
}
