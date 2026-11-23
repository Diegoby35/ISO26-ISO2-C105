package es.uclm.esi.iso2.servidor.administrador.configuracion;

import java.util.List;

import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;

/**
 * Configuración vigente tras la operación: todo lo que necesita la pantalla del administrador.
 *
 * @param tiposPrueba tipos de prueba del catálogo, en el orden en que se dieron de alta; no se puede modificar
 * @param horario     horario de citación vigente
 * @param aviso       confirmación de lo que se acaba de guardar; null en una consulta
 */
public record ResultadoConfiguracion(List<TipoPrueba> tiposPrueba, HorarioCitacion horario, String aviso) {

    public ResultadoConfiguracion {
        tiposPrueba = List.copyOf(tiposPrueba);
    }
}
