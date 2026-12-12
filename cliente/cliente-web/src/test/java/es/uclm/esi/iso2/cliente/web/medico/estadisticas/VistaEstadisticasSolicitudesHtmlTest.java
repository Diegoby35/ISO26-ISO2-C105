package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.estadisticas.EstadisticasSolicitudesHttp.FiltrosFormulario;
import es.uclm.esi.iso2.cliente.web.medico.estadisticas.RespuestaEstadisticasSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.UsoTipoPrueba;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

@DisplayName("CU22 cliente - Vista HTML de las estadísticas de solicitudes")
class VistaEstadisticasSolicitudesHtmlTest {

    private static final FiltrosFormulario FILTROS =
            new FiltrosFormulario("MED-1", "2026-12-01", "2026-12-09", "TAC-ABD", "URGENTE");
    private static final List<TipoPrueba> TIPOS = List.of(
            new TipoPrueba("TAC-ABD", "TAC abdominal", Modalidad.TAC, RequisitosPrueba.ninguno()),
            new TipoPrueba("ECO-ABD", "Ecografía abdominal", Modalidad.ECOGRAFIA, RequisitosPrueba.ninguno()));

    @Test
    @DisplayName("CE: el formulario rellena los filtros y marca el tipo y la prioridad elegidos")
    void formulario() {
        // Ejecutar
        String html = VistaEstadisticasSolicitudesHtml.formulario(FILTROS, TIPOS);
        String vacio = VistaEstadisticasSolicitudesHtml.formulario(
                new FiltrosFormulario(null, null, null, null, null), TIPOS);

        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("value=\"MED-1\"")),
                () -> assertTrue(html.contains("<option value=\"TAC-ABD\" selected>TAC abdominal (TAC-ABD)</option>")),
                () -> assertTrue(html.contains("<option value=\"URGENTE\" selected>Urgente</option>")),
                () -> assertTrue(html.contains("<option value=\"ECO-ABD\">")),
                () -> assertTrue(vacio.contains("<option value=\"\" selected>Todos</option>")),
                () -> assertTrue(vacio.contains("<option value=\"\" selected>Todas</option>")),
                () -> assertFalse(html.contains("Mis solicitudes por estado")));
    }

    @Test
    @DisplayName("CE: muestra el resumen, las esperas, el uso de recursos, la adherencia y el enlace al CSV")
    void estadisticas() {
        // Ejecutar
        String html = VistaEstadisticasSolicitudesHtml.estadisticas(FILTROS, TIPOS,
                RespuestaEstadisticasSolicitudes.correcta(EstadisticasDePrueba.estadisticas()));

        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("del 01/12/2026 al 09/12/2026")),
                () -> assertTrue(html.contains("Tipo de prueba: todos")),
                () -> assertTrue(html.contains("Prioridad: todas")),
                () -> assertTrue(html.contains("Calculadas el 09/12/2026 10:30")),
                () -> assertTrue(html.contains("<td>1</td><td>2</td><td>3</td><td>4</td><td>5</td><td>15</td>")),
                () -> assertTrue(html.contains("<td>Urgente</td><td>4</td><td>3</td><td>1,5</td><td>2</td><td>2,3</td>")),
                () -> assertTrue(html.contains("TAC abdominal (TAC-ABD)</td><td>TAC</td><td>3</td><td>2</td><td>1</td>")),
                () -> assertTrue(html.contains("<td>—</td>")),
                () -> assertTrue(html.contains("cumplidas: 3 · sin cumplir: 1")),
                () -> assertTrue(html.contains("Adherencia: 75,0 %")),
                () -> assertTrue(html.contains("href=\"/estadisticas-solicitudes/exportar?idMedico=MED-1&amp;desde="
                        + "2026-12-01&amp;hasta=2026-12-09&amp;codigoTipoPrueba=TAC-ABD&amp;prioridad=URGENTE\"")));
    }

    @Test
    @DisplayName("CE: con filtros aplicados los muestra, y avisa si no hay pruebas pedidas")
    void filtrosYSinPruebas() {
        // Ejecutar
        String html = VistaEstadisticasSolicitudesHtml.estadisticas(FILTROS, TIPOS, RespuestaEstadisticasSolicitudes
                .correcta(EstadisticasDePrueba.estadisticas(List.of(), "TAC-ABD", Prioridad.PREFERENTE)));

        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Tipo de prueba: TAC-ABD")),
                () -> assertTrue(html.contains("Prioridad: Preferente")),
                () -> assertTrue(html.contains("No ha pedido pruebas en el periodo.")));
    }

    @Test
    @DisplayName("ERR: los errores se muestran con su título y el formulario")
    void errores() {
        assertAll(
                () -> assertTrue(vistaError(TipoError.PERMISOS).contains("Sin permisos:")),
                () -> assertTrue(vistaError(TipoError.VALIDACION).contains("Revise los datos:")),
                () -> assertTrue(vistaError(TipoError.CONFLICTO).contains("No se puede realizar la operación:")),
                () -> assertTrue(vistaError(TipoError.VALIDACION).contains("Ver estadísticas")));
    }

    @Test
    @DisplayName("ERR: escapa los datos externos (<script>alert(1)</script>)")
    void escapaDatosExternos() {
        // Preparar
        String ataque = "<script>alert(1)</script>";
        FiltrosFormulario filtros = new FiltrosFormulario(ataque, ataque, ataque, ataque, ataque);
        List<TipoPrueba> tipos = List.of(new TipoPrueba(ataque, ataque, Modalidad.TAC, RequisitosPrueba.ninguno()));

        // Ejecutar
        String formulario = VistaEstadisticasSolicitudesHtml.formulario(filtros, tipos);
        String error = VistaEstadisticasSolicitudesHtml.estadisticas(filtros, tipos,
                RespuestaEstadisticasSolicitudes.error(TipoError.VALIDACION, ataque));
        String datos = VistaEstadisticasSolicitudesHtml.estadisticas(filtros, tipos, RespuestaEstadisticasSolicitudes
                .correcta(EstadisticasDePrueba.estadisticas(List.of(new UsoTipoPrueba(ataque, ataque, null, 1, 0, 0)),
                        ataque, null)));

        // Comprobar
        assertAll(
                () -> assertFalse(formulario.contains(ataque)),
                () -> assertFalse(error.contains(ataque)),
                () -> assertFalse(datos.contains(ataque)),
                () -> assertTrue(datos.contains("&lt;script&gt;")));
    }

    @Test
    @DisplayName("CE: el enlace del menú lleva el médico codificado")
    void enlaceDelMenu() {
        assertEquals("/estadisticas-solicitudes?idMedico=MED+1",
                VistaEstadisticasSolicitudesHtml.enlaceEstadisticas("MED 1"));
    }

    private static String vistaError(TipoError tipo) {
        return VistaEstadisticasSolicitudesHtml.estadisticas(FILTROS, TIPOS,
                RespuestaEstadisticasSolicitudes.error(tipo, "mensaje"));
    }
}
