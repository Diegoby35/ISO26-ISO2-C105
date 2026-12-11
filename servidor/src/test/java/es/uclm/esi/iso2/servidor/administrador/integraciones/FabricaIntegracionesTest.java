package es.uclm.esi.iso2.servidor.administrador.integraciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.integracion.ConexionesRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.EstadoConexion;
import es.uclm.esi.iso2.servidor.integracion.MonitorIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;
import es.uclm.esi.iso2.servidor.integracion.SistemasHospitalariosSimulados;

@DisplayName("CU36 - Fábrica de la integración con los sistemas hospitalarios")
class FabricaIntegracionesTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDateTime.of(2026, 12, 10, 12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("Configura los cuatro sistemas activos y, al comprobarlos, Admisión no responde")
    void datosDeEjemplo() {
        // Preparar
        EventoSistemaRepositoryEnMemoria eventos = new EventoSistemaRepositoryEnMemoria();
        RegistroActividad registro = new RegistroActividad(eventos, RELOJ);
        IIntegracionesService servicio = FabricaIntegraciones.crearConDatosDeEjemplo(new ConexionesRepositoryEnMemoria(),
                new SistemasHospitalariosSimulados(), new MonitorIntegraciones(registro, RELOJ), registro);
        // Ejecutar
        ResultadoIntegraciones antes = servicio.consultarIntegraciones(FabricaIntegraciones.ADMINISTRADOR_EJEMPLO);
        ResultadoIntegraciones despues = servicio.comprobarConexiones(FabricaIntegraciones.ADMINISTRADOR_EJEMPLO);
        // Comprobar
        assertAll(
                () -> assertTrue(antes.sistemas().stream().allMatch(s -> s.estado() == EstadoConexion.SIN_COMPROBAR)),
                () -> assertTrue(antes.sistemas().stream().allMatch(s -> s.conexion().tiempoEsperaSegundos()
                        == FabricaIntegraciones.TIEMPO_ESPERA_EJEMPLO)),
                () -> assertEquals(EstadoConexion.SIN_CONEXION, despues.sistemas().stream()
                        .filter(s -> s.sistema() == SistemaHospitalario.ADMISION).findFirst().orElseThrow().estado()),
                () -> assertEquals(3, despues.sistemas().stream()
                        .filter(s -> s.estado() == EstadoConexion.CONECTADA).count()),
                () -> assertEquals(1, despues.alertas().size()),
                () -> assertEquals(TipoEventoSistema.FALLO_INTEGRACION, eventos.obtenerTodos().get(0).tipo()));
    }

    @Test
    @DisplayName("La variante sin argumentos funciona y también exige ser administrador")
    void variantePorDefecto() {
        IIntegracionesService servicio = FabricaIntegraciones.crearConDatosDeEjemplo();
        assertAll(
                () -> assertEquals(4, servicio.consultarIntegraciones(FabricaIntegraciones.ADMINISTRADOR_EJEMPLO)
                        .sistemas().size()),
                () -> assertThrows(SecurityException.class, () -> servicio.consultarIntegraciones("MED-1")));
    }
}
