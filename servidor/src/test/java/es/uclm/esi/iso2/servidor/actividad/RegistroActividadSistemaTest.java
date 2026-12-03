package es.uclm.esi.iso2.servidor.actividad;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests del modelo compartido de la auditoría del sistema (CU34, D-36): evento, registro y repositorio. */
@DisplayName("CU34 - Registro de eventos del sistema")
class RegistroActividadSistemaTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 3, 10, 30);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static EventoSistema evento(String usuario, String detalle, ResultadoEvento resultado) {
        return new EventoSistema("E-1", AHORA, usuario, TipoEventoSistema.CAMBIO_ROL, "CU33", detalle, resultado);
    }

    @Nested
    @DisplayName("Evento del sistema")
    class Evento {

        @Test
        @DisplayName("CE: guarda los datos, quita espacios y sabe su categoría")
        void datosNormalizados() {
            // Ejecutar
            EventoSistema e = evento("  ADMIN-1 ", " Rol cambiado ", ResultadoEvento.CORRECTO);
            // Comprobar
            assertAll(
                    () -> assertEquals("ADMIN-1", e.idUsuario()),
                    () -> assertEquals("Rol cambiado", e.detalle()),
                    () -> assertEquals(CategoriaEvento.ADMINISTRACION, e.categoria()),
                    () -> assertFalse(e.anomalo()));
        }

        @Test
        @DisplayName("ERR: sin usuario se guarda como desconocido y sin detalle como texto vacío")
        void usuarioYDetalleAusentes() {
            // Ejecutar
            EventoSistema nulo = evento(null, null, ResultadoEvento.DENEGADO);
            EventoSistema blanco = evento("  ", "x", ResultadoEvento.FALLIDO);
            // Comprobar
            assertAll(
                    () -> assertEquals(EventoSistema.USUARIO_DESCONOCIDO, nulo.idUsuario()),
                    () -> assertEquals("", nulo.detalle()),
                    () -> assertEquals(EventoSistema.USUARIO_DESCONOCIDO, blanco.idUsuario()),
                    () -> assertTrue(nulo.anomalo()),
                    () -> assertTrue(blanco.anomalo()));
        }

        @Test
        @DisplayName("ERR: id, fecha, tipo, caso de uso y resultado son obligatorios")
        void camposObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new EventoSistema(null, AHORA, "U",
                            TipoEventoSistema.INICIO_SESION, "SSO", "", ResultadoEvento.CORRECTO)),
                    () -> assertThrows(NullPointerException.class, () -> new EventoSistema("E", null, "U",
                            TipoEventoSistema.INICIO_SESION, "SSO", "", ResultadoEvento.CORRECTO)),
                    () -> assertThrows(NullPointerException.class, () -> new EventoSistema("E", AHORA, "U",
                            null, "SSO", "", ResultadoEvento.CORRECTO)),
                    () -> assertThrows(NullPointerException.class, () -> new EventoSistema("E", AHORA, "U",
                            TipoEventoSistema.INICIO_SESION, null, "", ResultadoEvento.CORRECTO)),
                    () -> assertThrows(NullPointerException.class, () -> new EventoSistema("E", AHORA, "U",
                            TipoEventoSistema.INICIO_SESION, "SSO", "", null)));
        }

        @Test
        @DisplayName("Cada tipo de evento tiene categoría y nombre legible")
        void tiposDeEvento() {
            // Comprobar
            assertAll(
                    () -> assertEquals(CategoriaEvento.SESION, TipoEventoSistema.INICIO_SESION.categoria()),
                    () -> assertEquals(CategoriaEvento.SESION, TipoEventoSistema.CIERRE_SESION.categoria()),
                    () -> assertEquals("Cambio de configuración", TipoEventoSistema.CAMBIO_CONFIGURACION.descripcion()),
                    () -> assertTrue(List.of(TipoEventoSistema.values()).stream()
                            .allMatch(t -> t.categoria() != null && !t.descripcion().isBlank())));
        }
    }

    @Nested
    @DisplayName("Repositorio de solo añadir")
    class Repositorio {

        @Test
        @DisplayName("Conserva el orden de registro y devuelve una lista que no se puede modificar")
        void soloAnadir() {
            // Preparar
            IEventoSistemaRepository repositorio = new EventoSistemaRepositoryEnMemoria();
            EventoSistema primero = evento("A", "1", ResultadoEvento.CORRECTO);
            EventoSistema segundo = evento("B", "2", ResultadoEvento.CORRECTO);
            // Ejecutar
            repositorio.anadir(primero);
            repositorio.anadir(segundo);
            List<EventoSistema> todos = repositorio.obtenerTodos();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(primero, segundo), todos),
                    () -> assertThrows(UnsupportedOperationException.class, () -> todos.remove(0)),
                    () -> assertThrows(UnsupportedOperationException.class, () -> todos.add(primero)),
                    () -> assertThrows(NullPointerException.class, () -> repositorio.anadir(null)));
        }
    }

    @Nested
    @DisplayName("Registro de actividad")
    class Registro {

        @Test
        @DisplayName("Crea el evento con la hora del reloj, un identificador propio y lo añade al repositorio")
        void registra() {
            // Preparar
            IEventoSistemaRepository repositorio = new EventoSistemaRepositoryEnMemoria();
            IRegistroActividad registro = new RegistroActividad(repositorio, RELOJ);
            // Ejecutar
            EventoSistema e = registro.registrar("SSO", "MED-1", TipoEventoSistema.INICIO_SESION, "Entrada",
                    ResultadoEvento.CORRECTO);
            // Comprobar
            assertAll(
                    () -> assertEquals(AHORA, e.fechaHora()),
                    () -> assertTrue(e.id().startsWith("EVT-")),
                    () -> assertEquals(List.of(e), repositorio.obtenerTodos()));
        }

        @Test
        @DisplayName("ERR: exige repositorio y reloj")
        void dependenciasObligatorias() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new RegistroActividad(null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new RegistroActividad(new EventoSistemaRepositoryEnMemoria(), null)));
        }
    }
}
