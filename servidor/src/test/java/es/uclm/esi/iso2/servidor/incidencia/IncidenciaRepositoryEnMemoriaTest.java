package es.uclm.esi.iso2.servidor.incidencia;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("CU21 - Registro de incidencias en memoria (solo añadir)")
class IncidenciaRepositoryEnMemoriaTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 30, 10, 0);

    private final IncidenciaRepositoryEnMemoria repositorio = new IncidenciaRepositoryEnMemoria();

    private IncidenciaPrueba anadir(String idCita, String descripcion) {
        return repositorio.anadir(idCita, "MED-1", AHORA, TipoIncidencia.TECNICA, GravedadIncidencia.ORDINARIA,
                descripcion);
    }

    @Test
    @DisplayName("CE: asigna identificadores consecutivos y guarda todos los datos")
    void anadeConIdentificador() {
        // Ejecutar
        IncidenciaPrueba primera = anadir("CITA-1", "Primera");
        IncidenciaPrueba segunda = repositorio.anadir("CITA-1", "MED-2", AHORA.plusMinutes(5), TipoIncidencia.CLINICA,
                GravedadIncidencia.URGENTE, "Segunda");
        // Comprobar
        assertAll(
                () -> assertEquals("INC-1", primera.idIncidencia()),
                () -> assertEquals("INC-2", segunda.idIncidencia()),
                () -> assertEquals(new IncidenciaPrueba("INC-2", "CITA-1", "MED-2", AHORA.plusMinutes(5),
                        TipoIncidencia.CLINICA, GravedadIncidencia.URGENTE, "Segunda"), segunda));
    }

    @Test
    @DisplayName("CE: busca solo las de la cita pedida, en el orden en que se registraron, y admite incidencias iguales")
    void buscaPorCita() {
        // Preparar
        anadir("CITA-1", "Igual");
        anadir("CITA-2", "De otra cita");
        anadir("CITA-1", "Igual");
        // Ejecutar
        List<IncidenciaPrueba> encontradas = repositorio.buscarPorCita("CITA-1");
        // Comprobar
        assertEquals(List.of("INC-1", "INC-3"), encontradas.stream().map(IncidenciaPrueba::idIncidencia).toList());
    }

    @ParameterizedTest(name = "cita [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"CITA-SIN-INCIDENCIAS"})
    @DisplayName("ERR: una cita nula, vacía o sin incidencias devuelve una lista vacía")
    void sinResultados(String idCita) {
        // Preparar
        anadir("CITA-1", "Una");
        // Ejecutar y comprobar
        assertTrue(repositorio.buscarPorCita(idCita).isEmpty());
    }

    @Test
    @DisplayName("ERR: la lista devuelta no se puede modificar (no hay forma de borrar incidencias, D-12)")
    void listaNoModificable() {
        // Preparar
        anadir("CITA-1", "Una");
        List<IncidenciaPrueba> encontradas = repositorio.buscarPorCita("CITA-1");
        // Ejecutar y comprobar
        assertThrows(UnsupportedOperationException.class, encontradas::clear);
    }

    @Test
    @DisplayName("ERR: una incidencia sin descripción no se puede construir")
    void incidenciaIncompleta() {
        // Ejecutar
        NullPointerException error = assertThrows(NullPointerException.class, () -> anadir("CITA-1", null));
        // Comprobar
        assertEquals("La descripción es obligatoria", error.getMessage());
    }
}
