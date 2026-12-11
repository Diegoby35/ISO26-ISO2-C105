package es.uclm.esi.iso2.cliente.web.administracion.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.incidencias.RespuestaIncidenciasAdmision.TipoError;
import es.uclm.esi.iso2.servidor.administracion.incidencias.DatosCierreIncidencia;
import es.uclm.esi.iso2.servidor.administracion.incidencias.IGestionIncidenciasPacienteService;
import es.uclm.esi.iso2.servidor.administracion.incidencias.IncidenciaAdmision;
import es.uclm.esi.iso2.servidor.administracion.incidencias.ResultadoBandejaIncidencias;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;

/** Tests del controlador del CU08 (Admisión) con un doble del servicio escrito a mano (sin Mockito). */
@DisplayName("CU08 cliente - Controlador de la gestión de incidencias (Admisión)")
class IncidenciasAdmisionControladorTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 8, 12, 40);

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements IGestionIncidenciasPacienteService {
        String ultimoUsuario;
        DatosCierreIncidencia ultimosDatos;
        RuntimeException error;
        final ResultadoBandejaIncidencias bandeja = new ResultadoBandejaIncidencias(List.of(), List.of());
        final IncidenciaAdmision cerrada = new IncidenciaAdmision("I-1", "PAC-3", "C-1", FECHA, TipoCita.CONSULTA,
                TipoIncidenciaPaciente.RETRASO, "D", FECHA, EstadoIncidencia.CERRADA, "ADMVO-1", "R", FECHA);

        @Override
        public ResultadoBandejaIncidencias consultarIncidencias(String idAdministrativo) {
            ultimoUsuario = idAdministrativo;
            if (error != null) {
                throw error;
            }
            return bandeja;
        }

        @Override
        public IncidenciaAdmision cerrarIncidencia(String idAdministrativo, DatosCierreIncidencia datos) {
            ultimoUsuario = idAdministrativo;
            ultimosDatos = datos;
            if (error != null) {
                throw error;
            }
            return cerrada;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final IncidenciasAdmisionControlador controlador = new IncidenciasAdmisionControlador(servicio);

    @Test
    @DisplayName("ERR: el servicio es obligatorio")
    void servicioObligatorio() {
        // Ejecutar y comprobar
        assertThrows(NullPointerException.class, () -> new IncidenciasAdmisionControlador(null));
    }

    @Test
    @DisplayName("CE: consultar pasa el administrativo sin espacios y devuelve la bandeja")
    void consultar() {
        // Ejecutar
        RespuestaIncidenciasAdmision respuesta = controlador.consultar(" ADMVO-1 ");
        // Comprobar
        assertAll(
                () -> assertEquals("ADMVO-1", servicio.ultimoUsuario),
                () -> assertSame(servicio.bandeja, respuesta.bandeja()),
                () -> assertTrue(respuesta.esCorrecta()));
    }

    @Test
    @DisplayName("CE: cerrar pasa la incidencia sin espacios y la respuesta tal cual; los vacíos van como null")
    void cerrar() {
        // Ejecutar
        RespuestaIncidenciasAdmision respuesta = controlador.cerrar("ADMVO-1",
                FormularioCierre.desde(Map.of("idIncidencia", " I-1 ", "respuesta", " Resuelta ")));
        DatosCierreIncidencia correctos = servicio.ultimosDatos;
        controlador.cerrar(" ", FormularioCierre.desde(Map.of()));
        // Comprobar
        assertAll(
                () -> assertEquals(new DatosCierreIncidencia("I-1", " Resuelta "), correctos),
                () -> assertSame(servicio.cerrada, respuesta.cerrada()),
                () -> assertNull(servicio.ultimoUsuario),
                () -> assertNull(servicio.ultimosDatos.idIncidencia()),
                () -> assertEquals("", servicio.ultimosDatos.respuesta()));
    }

    @Test
    @DisplayName("ERR: traduce SecurityException, IllegalArgumentException e IllegalStateException")
    void traduce() {
        // Preparar y ejecutar
        servicio.error = new SecurityException("s");
        RespuestaIncidenciasAdmision permisos = controlador.consultar("X");
        servicio.error = new IllegalArgumentException("a");
        RespuestaIncidenciasAdmision validacion = controlador.cerrar("X", FormularioCierre.VACIO);
        servicio.error = new IllegalStateException("e");
        RespuestaIncidenciasAdmision conflicto = controlador.cerrar("X", FormularioCierre.VACIO);
        // Comprobar
        assertAll(
                () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                () -> assertEquals(TipoError.CONFLICTO, conflicto.error()),
                () -> assertEquals("e", conflicto.mensajeError()),
                () -> assertEquals("", RespuestaIncidenciasAdmision.error(TipoError.CONFLICTO, null).mensajeError()));
    }
}
