package es.uclm.esi.iso2.servidor.administrador.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.UsuariosPorRol;
import es.uclm.esi.iso2.servidor.Rol;

@DisplayName("CU37 - Fábrica de estadísticas globales")
class FabricaEstadisticasGlobalesTest {

    @Test
    @DisplayName("crea datos ficticios consultables para las cuatro gráficas del panel")
    void creaConDatosDeEjemplo() {
        // Preparar
        LocalDate hoy = LocalDate.of(2026, 12, 13);
        Clock reloj = Clock.fixed(hoy.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        IEstadisticasGlobalesService servicio = FabricaEstadisticasGlobales.crearConDatosDeEjemplo(reloj);

        // Ejecutar
        ResultadoEstadisticasGlobales resultado = servicio.consultarEstadisticas("ADMIN-1");

        // Comprobar
        assertEquals(3, resultado.solicitudesPorEstado().stream().mapToInt(
                ResultadoEstadisticasGlobales.SolicitudesPorEstado::cantidad).sum());
        assertEquals(2, resultado.citasPorEstado().stream().mapToInt(
                ResultadoEstadisticasGlobales.CitasPorEstado::cantidad).sum());
        assertEquals(3, resultado.usoPorTipo().size());
        assertEquals(2, resultado.usuariosPorRol().stream()
                .filter(rol -> rol.rol() == Rol.MEDICO).mapToInt(UsuariosPorRol::cantidad).sum());
    }
}
