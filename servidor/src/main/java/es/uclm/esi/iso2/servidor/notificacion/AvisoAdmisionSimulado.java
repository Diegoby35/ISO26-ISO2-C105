package es.uclm.esi.iso2.servidor.notificacion;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Aviso a Admisión simulado (CU08, D-53): no contacta con ningún sistema externo, solo guarda cada aviso, igual que
 * {@link EnvioAvisosInformeSimulado} en el CU06.
 */
public class AvisoAdmisionSimulado implements IAvisoAdmision {

    private final List<AvisoIncidenciaAdmision> avisos = new ArrayList<>();

    @Override
    public synchronized void avisar(AvisoIncidenciaAdmision aviso) {
        avisos.add(Objects.requireNonNull(aviso, "El aviso es obligatorio"));
    }

    /** Avisos enviados hasta ahora, en orden; la lista no se puede modificar. */
    public synchronized List<AvisoIncidenciaAdmision> avisos() {
        return List.copyOf(avisos);
    }
}
