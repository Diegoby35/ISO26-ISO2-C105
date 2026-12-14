package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.Rol;

/**
 * Reporte de uso de la plataforma en un periodo cerrado (CU38). Solo lleva datos agregados: no lleva
 * identificadores de usuarios ni de pacientes, ni datos clínicos (D-05).
 *
 * @param desde         primer día del periodo
 * @param hasta         último día del periodo
 * @param tipoUsuario   tipo de usuario filtrado, o {@code null} si son todos
 * @param generadoEn    fecha y hora en que se generó
 * @param resumen       totales del periodo
 * @param porTipoUsuario uso por tipo de usuario
 * @param porCasoDeUso  operaciones por caso de uso, de la más usada a la menos usada
 * @param porDia        actividad de cada día con uso, del más antiguo al más reciente
 */
public record ReporteUso(LocalDate desde, LocalDate hasta, Rol tipoUsuario, LocalDateTime generadoEn,
                         Resumen resumen, List<UsoPorTipoUsuario> porTipoUsuario,
                         List<UsoPorCasoDeUso> porCasoDeUso, List<UsoPorDia> porDia) {

    /** Etiqueta de los usuarios que no están en el directorio de roles (por ejemplo, credenciales no válidas). */
    public static final String SIN_ROL_CONOCIDO = "Sin rol conocido";

    public ReporteUso {
        Objects.requireNonNull(desde);
        Objects.requireNonNull(hasta);
        Objects.requireNonNull(generadoEn);
        Objects.requireNonNull(resumen);
        porTipoUsuario = List.copyOf(porTipoUsuario);
        porCasoDeUso = List.copyOf(porCasoDeUso);
        porDia = List.copyOf(porDia);
    }

    /** Número de días del periodo, los dos extremos incluidos. */
    public long dias() {
        return java.time.temporal.ChronoUnit.DAYS.between(desde, hasta) + 1;
    }

    /**
     * Totales del periodo.
     *
     * @param usuariosActivos         usuarios distintos con al menos una acción permitida
     * @param iniciosSesion           inicios de sesión correctos
     * @param iniciosSesionRechazados inicios de sesión denegados o fallidos
     * @param accionesAdministracion  acciones de administración (roles, permisos, configuración, auditoría, reportes)
     * @param accesosClinicos         accesos a datos clínicos (consultas, descargas, altas y cambios)
     * @param operacionesDenegadas    acciones y accesos rechazados por permisos o fallidos
     */
    public record Resumen(int usuariosActivos, int iniciosSesion, int iniciosSesionRechazados,
                          int accionesAdministracion, int accesosClinicos, int operacionesDenegadas) {

        /** Acciones de administración más accesos clínicos. */
        public int operaciones() {
            return accionesAdministracion + accesosClinicos;
        }
    }

    /** Uso de un tipo de usuario: cuántos usuarios distintos, inicios de sesión y operaciones. */
    public record UsoPorTipoUsuario(String tipoUsuario, int usuariosActivos, int iniciosSesion, int operaciones,
                                    int operacionesDenegadas) {
    }

    /** Operaciones registradas por un caso de uso (por ejemplo, "CU11" o "CU33"). */
    public record UsoPorCasoDeUso(String casoDeUso, int operaciones, int operacionesDenegadas) {
    }

    /** Actividad de un día. */
    public record UsoPorDia(LocalDate fecha, int iniciosSesion, int operaciones) {
    }
}
