package es.uclm.esi.iso2.servidor.administracion.informes;

import java.time.LocalDate;

/**
 * Filtros del informe operativo (CU31). Se validan en el servicio.
 *
 * @param desde            primer día del periodo, obligatorio
 * @param hasta            último día del periodo (incluido), obligatorio y como mucho un año después de desde
 * @param idMedico         médico por el que filtrar, o null para todos
 * @param codigoTipoPrueba tipo de prueba del catálogo por el que filtrar, o null para todos
 */
public record DatosInformeOperativo(LocalDate desde, LocalDate hasta, String idMedico, String codigoTipoPrueba) {
}
