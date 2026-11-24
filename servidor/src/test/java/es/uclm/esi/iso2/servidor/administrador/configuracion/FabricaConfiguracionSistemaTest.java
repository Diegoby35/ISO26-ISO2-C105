package es.uclm.esi.iso2.servidor.administrador.configuracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;

/** Tests de la fábrica del CU32: monta el servicio con los datos de ejemplo y el administrador de ejemplo. */
@DisplayName("CU32 - Fábrica de la configuración del sistema")
class FabricaConfiguracionSistemaTest {

    @Test
    @DisplayName("CE: el administrador de ejemplo ve el catálogo de ejemplo y el horario de lunes a viernes")
    void datosDeEjemplo() {
        // Preparar
        IConfiguracionSistemaService servicio = FabricaConfiguracionSistema.crearConDatosDeEjemplo();
        // Ejecutar
        ResultadoConfiguracion resultado =
                servicio.consultarConfiguracion(FabricaConfiguracionSistema.ADMINISTRADOR_EJEMPLO);
        // Comprobar
        assertAll(
                () -> assertEquals(5, resultado.tiposPrueba().size()),
                () -> assertEquals(HorarioCitacion.deEjemplo(), resultado.horario()),
                () -> assertThrows(SecurityException.class, () -> servicio.consultarConfiguracion("ADMVO-1")));
    }
}
