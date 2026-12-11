package es.uclm.esi.iso2.cliente.web.paciente.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.paciente.informes.FabricaAvisosInformes;

@DisplayName("CU06 cliente - Atención de peticiones HTTP de los avisos de informes")
class AvisosInformesHttpTest {

    private static final String PACIENTE = FabricaAvisosInformes.PACIENTE_EJEMPLO;

    private final AvisosInformesControlador controlador =
            new AvisosInformesControlador(FabricaAvisosInformes.crearConDatosDeEjemplo());

    private String atender(IntercambioFalso intercambio) throws IOException {
        AvisosInformesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin paciente muestra el acceso; con paciente, sus avisos")
    void accesoYAvisos() throws IOException {
        // Ejecutar
        String acceso = atender(IntercambioFalso.get(AvisosInformesHttp.RUTA_AVISOS_INFORMES));
        String avisos = atender(IntercambioFalso.get(AvisosInformesHttp.RUTA_AVISOS_INFORMES + "?idPaciente=" + PACIENTE));
        String noPaciente = atender(IntercambioFalso.get(AvisosInformesHttp.RUTA_AVISOS_INFORMES + "?idPaciente=MED-1"));
        // Comprobar
        assertAll(
                () -> assertTrue(acceso.contains("Ver mis avisos")),
                () -> assertFalse(acceso.contains("<table>")),
                () -> assertTrue(avisos.contains("Radiografía de tórax")),
                () -> assertTrue(avisos.contains("Marcar como leído")),
                () -> assertTrue(noPaciente.contains("Sin permisos")));
    }

    @Test
    @DisplayName("POST a /leido marca el aviso; un GET a /leido solo muestra los avisos")
    void marcar() throws IOException {
        // Ejecutar
        String get = atender(IntercambioFalso.get(AvisosInformesHttp.RUTA_MARCAR_LEIDO + "?idPaciente=" + PACIENTE
                + "&idAviso=AVISO-INF-CU07-2"));
        String post = atender(IntercambioFalso.post(AvisosInformesHttp.RUTA_MARCAR_LEIDO,
                "idPaciente=" + PACIENTE + "&idAviso=AVISO-INF-CU07-2"));
        String ajeno = atender(IntercambioFalso.post(AvisosInformesHttp.RUTA_MARCAR_LEIDO,
                "idPaciente=PAC-1&idAviso=AVISO-INF-CU07-2"));
        String sinPaciente = atender(IntercambioFalso.post(AvisosInformesHttp.RUTA_MARCAR_LEIDO,
                "idAviso=AVISO-INF-CU07-2"));
        // Comprobar
        assertAll(
                () -> assertTrue(get.contains("Marcar como leído")),
                () -> assertFalse(get.contains("Aviso marcado como leído.")),
                () -> assertTrue(post.contains("Aviso marcado como leído.")),
                () -> assertFalse(post.contains("<button type=\"submit\">Marcar como leído</button>")),
                () -> assertTrue(ajeno.contains("El aviso no existe o no es suyo.")),
                () -> assertTrue(sinPaciente.contains("Ver mis avisos")));
    }
}
