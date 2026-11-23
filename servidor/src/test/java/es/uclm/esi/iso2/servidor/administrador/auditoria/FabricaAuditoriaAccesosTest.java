package es.uclm.esi.iso2.servidor.administrador.auditoria;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;

/** Tests de la fábrica del CU35 con trazas de ejemplo. */
@DisplayName("CU35 - Fábrica con datos de ejemplo")
class FabricaAuditoriaAccesosTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 23).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("Monta el servicio con cuatro accesos de PAC-1 (uno denegado) y uno de PAC-2")
    void datosDeEjemplo() {
        // Preparar
        AccesoClinicoRepositoryEnMemoria registro = new AccesoClinicoRepositoryEnMemoria();
        // Ejecutar
        IAuditoriaAccesosService service = FabricaAuditoriaAccesos.crearConDatosDeEjemplo(registro, RELOJ);
        ResultadoAuditoria pac1 = service.consultarAccesos(FabricaAuditoriaAccesos.ADMINISTRADOR_EJEMPLO,
                new DatosConsultaAuditoria("PAC-1", null, null));
        // Comprobar
        assertAll(
                () -> assertEquals(5, registro.obtenerTodas().size()),
                () -> assertEquals(4, pac1.accesos().size()),
                () -> assertEquals(1, pac1.accesosDenegados()),
                () -> assertEquals("ACC-EJ-4", pac1.accesos().get(0).id()),
                () -> assertThrows(SecurityException.class, () -> service.consultarAccesos("MED-1",
                        new DatosConsultaAuditoria("PAC-1", null, null))));
    }

    @Test
    @DisplayName("La variante sin parámetros usa un registro nuevo y el reloj del sistema")
    void varianteSinParametros() {
        // Ejecutar
        IAuditoriaAccesosService service = FabricaAuditoriaAccesos.crearConDatosDeEjemplo();
        // Comprobar
        assertEquals(1, service.consultarAccesos(FabricaAuditoriaAccesos.ADMINISTRADOR_EJEMPLO,
                new DatosConsultaAuditoria("PAC-2", null, null)).accesos().size());
    }
}
