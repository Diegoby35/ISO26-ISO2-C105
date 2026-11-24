package es.uclm.esi.iso2.servidor.configuracion;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Parámetros de citación en memoria. Como el resto de datos del proyecto, es la implementación definitiva
 * (D-10): mientras el sistema está en marcha, lo que guarda el administrador queda guardado y lo lee el
 * CU25 en la siguiente cita. Es seguro con varias peticiones a la vez porque el horario es inmutable y se
 * cambia de una sola vez.
 */
public class ParametrosCitacionEnMemoria implements IParametrosCitacionEditables {

    private final AtomicReference<HorarioCitacion> horario;

    public ParametrosCitacionEnMemoria(HorarioCitacion horarioInicial) {
        this.horario = new AtomicReference<>(Objects.requireNonNull(horarioInicial));
    }

    @Override
    public HorarioCitacion horario() {
        return horario.get();
    }

    @Override
    public void guardarHorario(HorarioCitacion nuevo) {
        horario.set(Objects.requireNonNull(nuevo));
    }
}
