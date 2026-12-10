package es.uclm.esi.iso2.servidor.paciente.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

@DisplayName("CU06 - Temporizador de avisos y fábrica con datos de ejemplo")
class TemporizadorYFabricaAvisosInformesTest {

    /** Doble del servicio: guarda los canales con que se le llama y, si se le indica, falla. */
    private static final class ServicioFalso implements IAvisosInformesService {
        private final List<CanalNotificacion> llamadas = new ArrayList<>();
        private boolean fallar;

        @Override
        public ResultadoProcesamientoAvisos procesarInformesDisponibles(CanalNotificacion canal) {
            llamadas.add(canal);
            if (fallar) {
                throw new IllegalStateException("fallo simulado");
            }
            return new ResultadoProcesamientoAvisos(List.of(), 0);
        }

        @Override
        public List<ResultadoAvisoInforme> consultarAvisos(String idPaciente) {
            return List.of();
        }

        @Override
        public ResultadoAvisoInforme marcarComoLeido(String idPaciente, String idAviso) {
            return null;
        }
    }

    @Nested
    @DisplayName("Temporizador")
    class Temporizador {

        @ParameterizedTest(name = "canal {0} se usa como {1}")
        @CsvSource(value = {"SMS, SMS", "NULL, APP_MOVIL"}, nullValues = "NULL")
        @DisplayName("ejecuta el procesamiento con el canal indicado o, si no hay, con la app móvil")
        void canal(CanalNotificacion canal, CanalNotificacion esperado) {
            // Preparar
            ServicioFalso servicio = new ServicioFalso();
            TemporizadorAvisosInformes temporizador = new TemporizadorAvisosInformes(servicio, canal);
            // Ejecutar
            ResultadoProcesamientoAvisos resultado = temporizador.ejecutarUnaVez();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(esperado), servicio.llamadas),
                    () -> assertEquals(0, resultado.noAvisados()));
        }

        @Test
        @DisplayName("un fallo en una ejecución se registra y no se propaga")
        void fallo() {
            // Preparar
            ServicioFalso servicio = new ServicioFalso();
            servicio.fallar = true;
            // Ejecutar y comprobar
            assertNull(new TemporizadorAvisosInformes(servicio, null).ejecutarUnaVez());
        }

        @Test
        @DisplayName("se pone en marcha una sola vez y se puede parar aunque no esté en marcha")
        void iniciarYDetener() {
            // Preparar
            TemporizadorAvisosInformes temporizador = new TemporizadorAvisosInformes(new ServicioFalso(), null);
            temporizador.detener();
            // Ejecutar
            temporizador.iniciar(1, 1, TimeUnit.HOURS);
            temporizador.iniciar(1, 1, TimeUnit.HOURS);
            boolean enMarcha = temporizador.estaEnMarcha();
            temporizador.close();
            // Comprobar
            assertAll(
                    () -> assertTrue(enMarcha),
                    () -> assertFalse(temporizador.estaEnMarcha()));
        }
    }

    @Nested
    @DisplayName("Fábrica")
    class Fabrica {

        @Test
        @DisplayName("con los datos de ejemplo, PAC-3 tiene el aviso de la radiografía corregida y no el del borrador")
        void datosDeEjemplo() {
            // Ejecutar
            List<ResultadoAvisoInforme> lista = FabricaAvisosInformes.crearConDatosDeEjemplo()
                    .consultarAvisos(FabricaAvisosInformes.PACIENTE_EJEMPLO);
            // Comprobar
            assertAll(
                    () -> assertEquals(1, lista.size()),
                    () -> assertEquals("AVISO-INF-CU07-2", lista.get(0).idAviso()),
                    () -> assertEquals(FabricaHistorialPruebas.PRUEBA_INFORMADA, lista.get(0).idCita()),
                    () -> assertTrue(lista.get(0).actualizacion()),
                    () -> assertFalse(lista.get(0).leido()));
        }
    }
}
