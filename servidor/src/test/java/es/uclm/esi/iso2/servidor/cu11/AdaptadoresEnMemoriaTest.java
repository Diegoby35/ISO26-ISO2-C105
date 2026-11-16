package es.uclm.esi.iso2.servidor.cu11;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU11 - Adaptadores simulados y fábrica del servicio")
class AdaptadoresEnMemoriaTest {

    @Nested
    @DisplayName("Registro de pacientes en memoria")
    class Registro {

        private final IRegistroPacientes registro = new RegistroPacientesEnMemoria(
                Map.of("PAC-1", Set.of("MED-1"), "PAC-3", Set.of("MED-1", "MED-2")));

        @Test
        @DisplayName("sabe qué pacientes existen")
        void existePaciente() {
            assertTrue(registro.existePaciente("PAC-1"));
            assertFalse(registro.existePaciente("PAC-99"));
            assertFalse(registro.existePaciente(null));
        }

        @Test
        @DisplayName("un paciente puede estar a cargo de varios médicos")
        void relacionAsistencial() {
            assertTrue(registro.esPacienteDelMedico("PAC-3", "MED-1"));
            assertTrue(registro.esPacienteDelMedico("PAC-3", "MED-2"));
            assertFalse(registro.esPacienteDelMedico("PAC-1", "MED-2"));
            assertFalse(registro.esPacienteDelMedico("PAC-99", "MED-1"));
            assertFalse(registro.esPacienteDelMedico("PAC-1", null));
        }
    }

    @Nested
    @DisplayName("Control de acceso de médicos en memoria")
    class ControlAcceso {

        private final IControlAccesoMedico control = new ControlAccesoMedicoEnMemoria(Set.of("MED-1"));

        @Test
        @DisplayName("solo autoriza a los médicos de la lista")
        void soloMedicosDeLaLista() {
            assertTrue(control.esMedicoAutorizado("MED-1"));
            assertFalse(control.esMedicoAutorizado("ADM-1"));
            assertFalse(control.esMedicoAutorizado(null));
        }
    }

    @Nested
    @DisplayName("Fábrica con datos de ejemplo")
    class Fabrica {

        @Test
        @DisplayName("monta un servicio que registra una solicitud de extremo a extremo")
        void flujoCompleto() {
            SolicitudRepositoryEnMemoria repositorio = new SolicitudRepositoryEnMemoria();
            ISolicitudPruebasService service = FabricaSolicitudPruebas.crearConDatosDeEjemplo(repositorio);
            String codigo = service.consultarCatalogo().get(0).codigo();

            ResultadoSolicitud resultado = service.solicitarPrueba(FabricaSolicitudPruebas.MEDICO_EJEMPLO,
                    new DatosSolicitud("PAC-1", codigo, "Indicación", "Justificación", Prioridad.ORDINARIA));

            assertEquals(EstadoSolicitud.PENDIENTE, resultado.estado());
            assertEquals(1, repositorio.buscarPendientes().size());
        }

        @Test
        @DisplayName("aplica los permisos con los datos de ejemplo")
        void aplicaPermisos() {
            ISolicitudPruebasService service = FabricaSolicitudPruebas.crearConDatosDeEjemplo();
            DatosSolicitud paraPac2 = new DatosSolicitud("PAC-2", "RX-TORAX", "Indicación", "Justificación",
                    Prioridad.URGENTE);

            assertThrows(SecurityException.class,
                    () -> service.solicitarPrueba(FabricaSolicitudPruebas.MEDICO_EJEMPLO, paraPac2));
            assertEquals(EstadoSolicitud.PENDIENTE,
                    service.solicitarPrueba(FabricaSolicitudPruebas.OTRO_MEDICO_EJEMPLO, paraPac2).estado());
        }
    }
}
