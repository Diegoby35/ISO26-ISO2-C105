package es.uclm.esi.iso2.servidor.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Control de acceso de médicos en memoria")
class ControlAccesoMedicoEnMemoriaTest {

    private final IControlAccesoMedico control = new ControlAccesoMedicoEnMemoria(Set.of("MED-1"));

    @Test
    @DisplayName("solo autoriza a los médicos de la lista")
    void soloMedicosDeLaLista() {
        assertTrue(control.esMedicoAutorizado("MED-1"));
        assertFalse(control.esMedicoAutorizado("ADM-1"));
        assertFalse(control.esMedicoAutorizado(null));
    }
}
