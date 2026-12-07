package es.uclm.esi.iso2.cliente.web.medico.consultainformes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.web.medico.consultainformes.RespuestaConsulta.TipoError;
import es.uclm.esi.iso2.servidor.medico.consultainformes.FabricaConsultaInformes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.InformeConsultado;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResultadoImagenes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResumenInforme;

/**
 * Tests del controlador del CU19 (sub-issue #113) con el servicio real de la fábrica: comprueba que cada excepción del servidor se
 * convierte en el tipo de error que muestra la vista (D-17). CITA-CU19-1 es una radiografía de PAC-1 (a cargo de
 * MED-1) con imágenes y CITA-CU19-2, un TAC de PAC-3 con dos versiones firmadas y sin imágenes.
 */
@DisplayName("CU19 cliente - Controlador de consulta de informes")
class ConsultaInformesControladorTest {

    private final ConsultaInformesControlador controlador =
            new ConsultaInformesControlador(FabricaConsultaInformes.crearConDatosDeEjemplo());

    private static FormularioBusqueda formulario(String idMedico, String idPaciente, String desde, String hasta,
                                                 String tipo) {
        return new FormularioBusqueda(idMedico, idPaciente, desde, hasta, tipo);
    }

    @Test
    @DisplayName("buscar sin filtros devuelve los informes vigentes de los pacientes del médico")
    void buscarSinFiltros() {
        // Ejecutar
        RespuestaConsulta<List<ResumenInforme>> respuesta = controlador.buscar(formulario("MED-1", "", "", "", ""));
        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.esCorrecta()),
                () -> assertNull(respuesta.tipoError()),
                () -> assertTrue(respuesta.resultado().stream()
                        .anyMatch(r -> r.idCita().equals(FabricaConsultaInformes.PRUEBA_CON_IMAGENES))));
    }

    @ParameterizedTest(name = "[{index}] {0} → {5}")
    @DisplayName("buscar convierte cada error del servidor en su tipo")
    @CsvSource(delimiter = '|', nullValues = "NULO", value = {
        "MED-9 |      |            |            |        | PERMISOS   | Solo un médico autorizado",
        "MED-2 | PAC-1|            |            |        | PERMISOS   | no está a su cargo",
        "MED-1 |      | 07-12-2026 |            |        | VALIDACION | La fecha «desde» no es válida",
        "MED-1 |      |            | mañana     |        | VALIDACION | La fecha «hasta» no es válida",
        "MED-1 |      | 2026-12-08 | 2026-12-07 |        | VALIDACION | no puede ser posterior",
        "MED-1 |      |            |            | NO-HAY | VALIDACION | no está en el catálogo"
    })
    void buscarConError(String idMedico, String idPaciente, String desde, String hasta, String tipo,
                        TipoError esperado, String mensaje) {
        // Ejecutar
        RespuestaConsulta<List<ResumenInforme>> respuesta =
                controlador.buscar(formulario(idMedico, idPaciente, desde, hasta, tipo));
        // Comprobar
        assertAll(
                () -> assertFalse(respuesta.esCorrecta()),
                () -> assertEquals(esperado, respuesta.tipoError()),
                () -> assertTrue(respuesta.mensaje().contains(mensaje), respuesta.mensaje()));
    }

    @Test
    @DisplayName("abrir un informe devuelve la versión vigente; una prueba ajena o vacía da error")
    void abrirInforme() {
        // Ejecutar
        RespuestaConsulta<InformeConsultado> correcta =
                controlador.abrirInforme("MED-1", FabricaConsultaInformes.PRUEBA_SIN_IMAGENES);
        RespuestaConsulta<InformeConsultado> ajena = controlador.abrirInforme("MED-2", "CITA-CU19-1");
        RespuestaConsulta<InformeConsultado> vacia = controlador.abrirInforme("MED-1", " ");
        // Comprobar
        assertAll(
                () -> assertTrue(correcta.esCorrecta()),
                () -> assertEquals(2, correcta.resultado().informe().version()),
                () -> assertEquals(TipoError.PERMISOS, ajena.tipoError()),
                () -> assertEquals(TipoError.VALIDACION, vacia.tipoError()),
                () -> assertEquals("Indique la cita de la prueba", vacia.mensaje()));
    }

    @Test
    @DisplayName("ver imágenes devuelve el estudio o el aviso de que el PACS no tiene imágenes")
    void verImagenes() {
        // Ejecutar
        RespuestaConsulta<ResultadoImagenes> conEstudio =
                controlador.verImagenes("MED-1", FabricaConsultaInformes.PRUEBA_CON_IMAGENES);
        RespuestaConsulta<ResultadoImagenes> sinEstudio =
                controlador.verImagenes("MED-1", FabricaConsultaInformes.PRUEBA_SIN_IMAGENES);
        // Comprobar
        assertAll(
                () -> assertTrue(conEstudio.resultado().hayEstudio()),
                () -> assertFalse(sinEstudio.resultado().hayEstudio()),
                () -> assertEquals(ResultadoImagenes.AVISO_SIN_ESTUDIO, sinEstudio.resultado().aviso()));
    }

    @Test
    @DisplayName("ofrece los tipos de prueba del catálogo para el desplegable")
    void tiposDePrueba() {
        // Ejecutar y comprobar
        assertFalse(controlador.tiposDePrueba().isEmpty());
    }
}
