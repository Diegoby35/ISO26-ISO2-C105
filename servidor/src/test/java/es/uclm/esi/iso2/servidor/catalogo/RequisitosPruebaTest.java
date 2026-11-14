package es.uclm.esi.iso2.servidor.catalogo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Requisitos de un tipo de prueba")
class RequisitosPruebaTest {

    @Test
    @DisplayName("convierte los textos nulos en vacíos para que el cliente no reciba null")
    void nulosAVacios() {
        RequisitosPrueba req = new RequisitosPrueba(null, false, true, null);

        assertEquals("", req.preparacionPrevia());
        assertEquals("", req.requisitosSeguridad());
        assertTrue(req.requiereConsentimiento());
    }

    @Test
    @DisplayName("conserva los textos informados")
    void conservaTextos() {
        RequisitosPrueba req = new RequisitosPrueba("Vejiga llena", false, false, "Descartar embarazo");

        assertEquals("Vejiga llena", req.preparacionPrevia());
        assertEquals("Descartar embarazo", req.requisitosSeguridad());
    }

    @Test
    @DisplayName("ninguno() representa una prueba sin requisitos especiales")
    void ninguno() {
        RequisitosPrueba req = RequisitosPrueba.ninguno();

        assertTrue(req.preparacionPrevia().isEmpty());
        assertFalse(req.requiereContraste());
        assertFalse(req.requiereConsentimiento());
        assertTrue(req.requisitosSeguridad().isEmpty());
    }
}
