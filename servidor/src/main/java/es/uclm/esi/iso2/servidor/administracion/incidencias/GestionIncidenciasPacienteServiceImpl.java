package es.uclm.esi.iso2.servidor.administracion.incidencias;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaPacienteRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPaciente;

/**
 * Lógica del CU08, parte de Admisión (D-53). Lee las incidencias que comunican los pacientes y las cierra.
 *
 * <p>Orden de las comprobaciones al cerrar: personal de Admisión ({@code SecurityException}), datos
 * ({@code IllegalArgumentException}: incidencia y respuesta obligatoria de hasta {@value #MAX_RESPUESTA}
 * caracteres), la incidencia existe ({@code IllegalArgumentException}) y está abierta
 * ({@code IllegalStateException}). Comprobar el estado y guardarla se hace bloqueando el registro de incidencias, así
 * que dos administrativos no pueden cerrar la misma a la vez.</p>
 */
public class GestionIncidenciasPacienteServiceImpl implements IGestionIncidenciasPacienteService {

    /** Longitud máxima de la respuesta, igual que los motivos del CU03, el CU04 y el CU26. */
    public static final int MAX_RESPUESTA = 500;

    private final IControlAccesoAdministrativo controlAcceso;
    private final IIncidenciaPacienteRepository incidencias;
    private final ICitaRepository citas;
    private final Clock reloj;

    public GestionIncidenciasPacienteServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                                 IIncidenciaPacienteRepository incidencias, ICitaRepository citas,
                                                 Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.incidencias = Objects.requireNonNull(incidencias, "El registro de incidencias es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoBandejaIncidencias consultarIncidencias(String idAdministrativo) {
        autorizar(idAdministrativo);
        return new ResultadoBandejaIncidencias(
                incidencias.buscarAbiertas().stream().map(this::paraAdmision).toList(),
                incidencias.buscarCerradas().stream().map(this::paraAdmision).toList());
    }

    @Override
    public IncidenciaAdmision cerrarIncidencia(String idAdministrativo, DatosCierreIncidencia datos) {
        // 1. Solo el personal de Admisión
        autorizar(idAdministrativo);
        // 2. Datos completos y válidos
        if (datos == null) {
            throw new IllegalArgumentException("Indique la incidencia y la respuesta para el paciente.");
        }
        String idIncidencia = obligatorio(datos.idIncidencia(), "Indique la incidencia que quiere cerrar.");
        String respuesta = obligatorio(datos.respuesta(), "Escriba la respuesta para el paciente.");
        if (respuesta.length() > MAX_RESPUESTA) {
            throw new IllegalArgumentException("La respuesta no puede superar los " + MAX_RESPUESTA + " caracteres.");
        }
        synchronized (incidencias) {
            // 3. La incidencia existe
            IncidenciaPaciente incidencia = incidencias.buscarPorId(idIncidencia)
                    .orElseThrow(() -> new IllegalArgumentException("La incidencia no existe."));
            // 4. Está abierta
            if (incidencia.estado() != EstadoIncidencia.ABIERTA) {
                throw new IllegalStateException("La incidencia ya está cerrada.");
            }
            IncidenciaPaciente cerrada = incidencias.actualizar(
                    incidencia.cerrar(idAdministrativo, respuesta, LocalDateTime.now(reloj)));
            return paraAdmision(cerrada);
        }
    }

    private IncidenciaAdmision paraAdmision(IncidenciaPaciente incidencia) {
        Optional<Cita> cita = citas.buscarPorId(incidencia.idCita());
        return new IncidenciaAdmision(incidencia.id(), incidencia.idPaciente(), incidencia.idCita(),
                cita.map(Cita::getFechaHora).orElse(null), cita.map(Cita::getTipo).orElse(null), incidencia.tipo(),
                incidencia.descripcion(), incidencia.comunicadaEn(), incidencia.estado(),
                incidencia.idAdministrativo(), incidencia.respuesta(), incidencia.cerradaEn());
    }

    private void autorizar(String idAdministrativo) {
        if (!controlAcceso.esAdministrativo(idAdministrativo)) {
            throw new SecurityException("Solo el personal de Admisión puede gestionar las incidencias de los "
                    + "pacientes.");
        }
    }

    private static String obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }
}
