package es.uclm.esi.iso2.cliente.web.administrador.reportes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.administrador.reportes.ReportesUsoControlador.Periodo;
import es.uclm.esi.iso2.cliente.web.administrador.reportes.RespuestaReportesUso.TipoError;
import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.administrador.reportes.ArchivoReporte;
import es.uclm.esi.iso2.servidor.administrador.reportes.DatosReporteUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.FabricaReportesUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.FormatoReporte;
import es.uclm.esi.iso2.servidor.administrador.reportes.IReportesUsoService;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;

@DisplayName("CU38 cliente - Controlador de los reportes de uso")
class ReportesUsoControladorTest {

    /** Hoy es el 13/12/2026. */
    private static final Clock RELOJ = Clock.fixed(LocalDate.of(2026, 12, 13).atTime(9, 0).toInstant(ZoneOffset.UTC),
            ZoneOffset.UTC);

    /** Servicio que guarda lo que le llega y delega en el real, para comprobar las fechas que calcula el cliente. */
    private static final class ServicioEspia implements IReportesUsoService {
        private final IReportesUsoService real;
        DatosReporteUso datos;
        FormatoReporte formato;

        ServicioEspia() {
            EventoSistemaRepositoryEnMemoria eventos = new EventoSistemaRepositoryEnMemoria();
            real = FabricaReportesUso.crearConDatosDeEjemplo(eventos, new AccesoClinicoRepositoryEnMemoria(),
                    new RegistroActividad(eventos, RELOJ), RELOJ);
        }

        @Override
        public ReporteUso generarReporte(String idAdministrador, DatosReporteUso datos) {
            this.datos = datos;
            return real.generarReporte(idAdministrador, datos);
        }

        @Override
        public ArchivoReporte exportarReporte(String idAdministrador, DatosReporteUso datos, FormatoReporte formato) {
            this.datos = datos;
            this.formato = formato;
            return real.exportarReporte(idAdministrador, datos, formato);
        }
    }

    private final ServicioEspia servicio = new ServicioEspia();
    private final ReportesUsoControlador controlador = new ReportesUsoControlador(servicio, RELOJ);

    @Nested
    @DisplayName("Periodos rápidos (CA1)")
    class Periodos {

        @Test
        @DisplayName("Último mes: el mes anterior completo")
        void mesAnterior() {
            controlador.generar("ADMIN-1", "ultimo-mes", null, null, "");
            assertEquals(new DatosReporteUso(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null),
                    servicio.datos);
        }

        @Test
        @DisplayName("Último trimestre: los tres meses anteriores completos")
        void trimestreAnterior() {
            controlador.generar("ADMIN-1", "ultimo-trimestre", "2020-01-01", "2020-01-02", "MEDICO");
            assertEquals(new DatosReporteUso(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 11, 30), Rol.MEDICO),
                    servicio.datos);
        }

        @Test
        @DisplayName("En enero, el mes y el trimestre anteriores son del año anterior")
        void cambioDeAno() {
            ReportesUsoControlador enero = new ReportesUsoControlador(servicio,
                    Clock.fixed(LocalDate.of(2027, 1, 5).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
            assertAll(
                    () -> assertEquals(LocalDate.of(2026, 12, 1),
                            enero.datos(Periodo.MES_ANTERIOR, null, null, null).desde()),
                    () -> assertEquals(LocalDate.of(2026, 10, 1),
                            enero.datos(Periodo.TRIMESTRE_ANTERIOR, null, null, null).desde()),
                    () -> assertEquals(LocalDate.of(2026, 12, 31),
                            enero.datos(Periodo.TRIMESTRE_ANTERIOR, null, null, null).hasta()));
        }

        @Test
        @DisplayName("Personalizado: las fechas del formulario; las que no se reconocen llegan vacías")
        void personalizado() {
            assertAll(
                    () -> assertEquals(new DatosReporteUso(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 12), null),
                            controlador.datos(Periodo.PERSONALIZADO, " 2026-12-01 ", "2026-12-12", null)),
                    () -> assertEquals(new DatosReporteUso(null, null, null),
                            controlador.datos(Periodo.PERSONALIZADO, "01/12/2026", "", null)));
        }

        @Test
        @DisplayName("Un periodo desconocido o vacío se trata como personalizado")
        void periodoDesconocido() {
            assertAll(
                    () -> assertEquals(Periodo.PERSONALIZADO, Periodo.desde("semana")),
                    () -> assertEquals(Periodo.PERSONALIZADO, Periodo.desde(null)),
                    () -> assertEquals(Periodo.MES_ANTERIOR, Periodo.desde(" ultimo-mes ")));
        }
    }

    @Nested
    @DisplayName("Errores del servidor y del formulario")
    class Errores {

        @Test
        @DisplayName("Sin permiso: error de permisos")
        void sinPermiso() {
            RespuestaReportesUso r = controlador.generar("MED-1", "ultimo-mes", null, null, null);
            assertEquals(TipoError.PERMISOS, r.error());
        }

        @Test
        @DisplayName("Periodo personalizado sin fechas o que llega a hoy: error de validación")
        void periodoNoValido() {
            assertAll(
                    () -> assertEquals(TipoError.VALIDACION,
                            controlador.generar("ADMIN-1", "personalizado", "", "", null).error()),
                    () -> assertEquals(TipoError.VALIDACION,
                            controlador.generar("ADMIN-1", "personalizado", "2026-12-01", "2026-12-13", null).error()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"DIRECTOR", "medicos"})
        @DisplayName("Un tipo de usuario que no existe: error de validación con el texto escrito")
        void tipoDesconocido(String tipo) {
            RespuestaReportesUso r = controlador.generar("ADMIN-1", "ultimo-mes", null, null, tipo);
            assertAll(
                    () -> assertEquals(TipoError.VALIDACION, r.error()),
                    () -> assertTrue(r.mensajeError().contains(tipo)));
        }

        @Test
        @DisplayName("El tipo de usuario se acepta en minúsculas")
        void tipoEnMinusculas() {
            controlador.generar("ADMIN-1", "ultimo-mes", null, null, "paciente");
            assertEquals(Rol.PACIENTE, servicio.datos.tipoUsuario());
        }
    }

    @Nested
    @DisplayName("Descarga (CA2)")
    class Descarga {

        @Test
        @DisplayName("csv y PDF, sin importar mayúsculas")
        void formatos() {
            RespuestaReportesUso csv = controlador.descargar("ADMIN-1", "ultimo-mes", null, null, null, "csv");
            FormatoReporte pedidoCsv = servicio.formato;
            RespuestaReportesUso pdf = controlador.descargar("ADMIN-1", "ultimo-mes", null, null, null, " PDF ");
            assertAll(
                    () -> assertEquals(FormatoReporte.CSV, pedidoCsv),
                    () -> assertEquals(FormatoReporte.PDF, servicio.formato),
                    () -> assertEquals("reporte-uso_2026-11-01_2026-11-30.csv", csv.archivo().nombre()),
                    () -> assertEquals("reporte-uso_2026-11-01_2026-11-30.pdf", pdf.archivo().nombre()),
                    () -> assertNull(csv.reporte()));
        }

        @Test
        @DisplayName("Un formato que no existe llega vacío y el servidor lo rechaza")
        void formatoDesconocido() {
            assertAll(
                    () -> assertEquals(TipoError.VALIDACION,
                            controlador.descargar("ADMIN-1", "ultimo-mes", null, null, null, "xlsx").error()),
                    () -> assertEquals(TipoError.VALIDACION,
                            controlador.descargar("ADMIN-1", "ultimo-mes", null, null, null, null).error()));
        }
    }

    @Test
    @DisplayName("El servicio y el reloj son obligatorios")
    void dependenciasObligatorias() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new ReportesUsoControlador(null, RELOJ)),
                () -> assertThrows(NullPointerException.class, () -> new ReportesUsoControlador(servicio, null)));
    }
}
