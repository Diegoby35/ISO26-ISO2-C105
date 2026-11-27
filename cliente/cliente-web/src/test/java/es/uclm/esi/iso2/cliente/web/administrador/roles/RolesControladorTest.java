package es.uclm.esi.iso2.cliente.web.administrador.roles;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.roles.RespuestaRoles.TipoError;
import es.uclm.esi.iso2.servidor.IGestionRolesService;
import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.Usuario;

/**
 * Tests del controlador del CU33 en el cliente web. Solo JUnit Jupiter: el servicio del servidor se
 * sustituye por un doble escrito a mano que registra las llamadas que recibe.
 */
@DisplayName("CU33 cliente - Controlador de roles y permisos")
class RolesControladorTest {

    private static final List<Usuario> USUARIOS =
            List.of(new Usuario("MED-1", "Médica", Rol.MEDICO, true, Set.of("SOLICITAR_PRUEBAS")));

    /** Doble del servicio: anota cada llamada y lanza el error indicado en las operaciones de cambio. */
    private static final class ServicioFalso implements IGestionRolesService {
        final List<String> llamadas = new ArrayList<>();
        Rol ultimoRol;
        RuntimeException errorALanzar;

        @Override
        public List<Usuario> buscarUsuarios(String idSolicitante, String filtroNombre) {
            llamadas.add("buscar " + idSolicitante + " " + filtroNombre);
            if (errorALanzar instanceof SecurityException) {
                throw errorALanzar;
            }
            return USUARIOS;
        }

        @Override
        public void asignarOModificarRol(String idSolicitante, String idUsuarioObjetivo, Rol nuevoRol) {
            ultimoRol = nuevoRol;
            cambiar("rol " + idUsuarioObjetivo);
        }

        @Override
        public void asignarPermiso(String idSolicitante, String idUsuarioObjetivo, String permiso) {
            cambiar("asignar " + idUsuarioObjetivo + " " + permiso);
        }

        @Override
        public void revocarPermiso(String idSolicitante, String idUsuarioObjetivo, String permiso) {
            cambiar("revocar " + idUsuarioObjetivo + " " + permiso);
        }

        private void cambiar(String llamada) {
            llamadas.add(llamada);
            if (errorALanzar != null) {
                throw errorALanzar;
            }
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final RolesControlador controlador = new RolesControlador(servicio);

    @Test
    @DisplayName("ERR: no se puede crear sin servicio")
    void sinServicio() {
        assertThrows(NullPointerException.class, () -> new RolesControlador(null));
    }

    @Test
    @DisplayName("buscar devuelve los usuarios del servidor sin aviso")
    void buscar() {
        // Ejecutar
        RespuestaRoles respuesta = controlador.buscar("ADMIN-1", "méd");
        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.esCorrecta()),
                () -> assertEquals(USUARIOS, respuesta.usuarios()),
                () -> assertNull(respuesta.aviso()),
                () -> assertEquals(List.of("buscar ADMIN-1 méd"), servicio.llamadas));
    }

    @Nested
    @DisplayName("Cambios de rol y permisos")
    class Cambios {

        @Test
        @DisplayName("cambiar el rol convierte el texto, hace el cambio y vuelve a buscar con el mismo filtro")
        void cambiarRol() {
            // Ejecutar
            RespuestaRoles respuesta = controlador.cambiarRol("ADMIN-1", "MED-1", " administrativo ", "méd");
            // Comprobar
            assertAll(
                    () -> assertEquals(Rol.ADMINISTRATIVO, servicio.ultimoRol),
                    () -> assertEquals(List.of("rol MED-1", "buscar ADMIN-1 méd"), servicio.llamadas),
                    () -> assertEquals("Rol de MED-1 actualizado.", respuesta.aviso()));
        }

        @Test
        @DisplayName("CE no válidas: un rol desconocido o vacío se envía como null para que lo rechace el servidor")
        void rolNoValido() {
            // Ejecutar y comprobar
            assertAll(
                    () -> {
                        controlador.cambiarRol("ADMIN-1", "MED-1", "JEFE", null);
                        assertNull(servicio.ultimoRol);
                    },
                    () -> {
                        controlador.cambiarRol("ADMIN-1", "MED-1", " ", null);
                        assertNull(servicio.ultimoRol);
                    },
                    () -> {
                        controlador.cambiarRol("ADMIN-1", "MED-1", null, null);
                        assertNull(servicio.ultimoRol);
                    });
        }

        @Test
        @DisplayName("asignar y revocar un permiso hacen el cambio y vuelven a buscar")
        void permisos() {
            // Ejecutar
            RespuestaRoles asignado = controlador.asignarPermiso("ADMIN-1", "MED-1", "VER_INFORMES", "");
            RespuestaRoles revocado = controlador.revocarPermiso("ADMIN-1", "MED-1", "VER_INFORMES", "");
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("asignar MED-1 VER_INFORMES", "buscar ADMIN-1 ",
                            "revocar MED-1 VER_INFORMES", "buscar ADMIN-1 "), servicio.llamadas),
                    () -> assertEquals("Permiso asignado a MED-1.", asignado.aviso()),
                    () -> assertEquals("Permiso revocado a MED-1.", revocado.aviso()));
        }
    }

    @Nested
    @DisplayName("Traducción de los errores del servidor")
    class Errores {

        @Test
        @DisplayName("SecurityException es un error de permisos")
        void permisos() {
            servicio.errorALanzar = new SecurityException("Acceso denegado");
            RespuestaRoles respuesta = controlador.buscar("MED-1", null);
            assertAll(
                    () -> assertFalse(respuesta.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, respuesta.tipoError()),
                    () -> assertEquals("Acceso denegado", respuesta.mensaje()));
        }

        @Test
        @DisplayName("IllegalArgumentException es un error de datos y no se vuelve a buscar")
        void validacion() {
            servicio.errorALanzar = new IllegalArgumentException("Usuario no encontrado.");
            RespuestaRoles respuesta = controlador.asignarPermiso("ADMIN-1", "X", "P", null);
            assertAll(
                    () -> assertEquals(TipoError.VALIDACION, respuesta.tipoError()),
                    () -> assertEquals(List.of("asignar X P"), servicio.llamadas));
        }

        @Test
        @DisplayName("IllegalStateException es un conflicto")
        void conflicto() {
            servicio.errorALanzar = new IllegalStateException("Último administrador");
            assertEquals(TipoError.CONFLICTO, controlador.revocarPermiso("ADMIN-1", "ADMIN-1", "P", null).tipoError());
        }
    }
}
