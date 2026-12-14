package es.uclm.esi.iso2.servidor.administrador.estadisticas;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

/**
 * Datos agregados del CU37, sin identificadores de usuarios, pacientes, citas ni solicitudes.
 *
 * @param generadoEn fecha en que se consultaron los repositorios compartidos
 * @param desdeTendencia primer día del mes inicial de la serie móvil de doce meses
 */
public record ResultadoEstadisticasGlobales(LocalDate generadoEn, LocalDate desdeTendencia,
                                            List<UsuariosPorRol> usuariosPorRol,
                                            List<SolicitudesPorEstado> solicitudesPorEstado,
                                            List<CitasPorEstado> citasPorEstado,
                                            List<TendenciaMensual> tendenciaMensual,
                                            List<UsoTipoPrueba> usoPorTipo) {

    public ResultadoEstadisticasGlobales {
        usuariosPorRol = List.copyOf(usuariosPorRol);
        solicitudesPorEstado = List.copyOf(solicitudesPorEstado);
        citasPorEstado = List.copyOf(citasPorEstado);
        tendenciaMensual = List.copyOf(tendenciaMensual);
        usoPorTipo = List.copyOf(usoPorTipo);
    }

    public record UsuariosPorRol(Rol rol, int cantidad, int porcentajeGrafico) {
    }

    public record SolicitudesPorEstado(EstadoSolicitud estado, int cantidad) {
    }

    public record CitasPorEstado(EstadoCita estado, int cantidad) {
    }

    public record TendenciaMensual(LocalDate mes, int solicitudes, int citas,
                                   int porcentajeSolicitudes, int porcentajeCitas) {
    }

    public record UsoTipoPrueba(String codigo, String nombre, Modalidad modalidad,
                                int solicitudes, int porcentajeGrafico) {
    }
}
