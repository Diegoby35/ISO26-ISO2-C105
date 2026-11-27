package es.uclm.esi.iso2.servidor.medico.realizacion;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Lógica del CU20 (D-20). Comprueba, por este orden, los permisos, los datos, la cita, su estado y los
 * requisitos del tipo de prueba; después marca la cita y la solicitud como realizadas y guarda el registro.
 */
public class RegistroRealizacionServiceImpl implements IRegistroRealizacionService {

    private final IControlAccesoMedico controlAcceso;
    private final ICitaRepository citas;
    private final ISolicitudRepository solicitudes;
    private final ICatalogoPruebas catalogo;
    private final IRealizacionRepository realizaciones;
    private final Clock reloj;

    public RegistroRealizacionServiceImpl(IControlAccesoMedico controlAcceso, ICitaRepository citas,
                                          ISolicitudRepository solicitudes, ICatalogoPruebas catalogo,
                                          IRealizacionRepository realizaciones, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.citas = Objects.requireNonNull(citas);
        this.solicitudes = Objects.requireNonNull(solicitudes);
        this.catalogo = Objects.requireNonNull(catalogo);
        this.realizaciones = Objects.requireNonNull(realizaciones);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public ResultadoRealizacion consultarCita(String idMedico, String idCita) {
        comprobarPermisos(idMedico);
        CitaDePrueba prueba = cargar(idCita);
        return resultado(prueba);
    }

    /**
     * Comprobar el estado y guardar la cita, la solicitud y la realización se hace como una unidad, bloqueando
     * el repositorio de citas compartido: dos peticiones a la vez sobre la misma cita no pueden registrarla dos
     * veces, aunque lleguen por instancias distintas del servicio (D-20).
     */
    @Override
    public ResultadoRealizacion registrarRealizacion(String idMedico, DatosRealizacion datos) {
        comprobarPermisos(idMedico);
        String observaciones = validarDatos(datos);
        synchronized (citas) {
            CitaDePrueba prueba = cargar(datos.idCita());
            comprobarEstado(prueba);
            comprobarRequisitos(prueba, datos);

            prueba.cita().marcarRealizada();
            citas.guardar(prueba.cita());
            solicitudes.guardar(prueba.solicitud().conEstado(EstadoSolicitud.REALIZADA));
            realizaciones.guardar(new RegistroRealizacion(prueba.cita().getId(), prueba.solicitud().idSolicitud(),
                    idMedico.strip(), datos.fechaHora(), observaciones, datos.preparacionConfirmada(),
                    datos.consentimientoConfirmado()));
            return resultado(cargar(prueba.cita().getId()));
        }
    }

    private void comprobarPermisos(String idMedico) {
        if (idMedico == null || idMedico.isBlank() || !controlAcceso.esMedicoAutorizado(idMedico.strip())) {
            throw new SecurityException("Solo un médico autorizado puede registrar la realización de una prueba");
        }
    }

    /** Comprueba los datos que no dependen de la cita y devuelve las observaciones normalizadas. */
    private String validarDatos(DatosRealizacion datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos de la realización");
        }
        if (datos.fechaHora() == null) {
            throw new IllegalArgumentException("La fecha y hora de realización es obligatoria");
        }
        if (datos.fechaHora().isAfter(LocalDateTime.now(reloj))) {
            throw new IllegalArgumentException("La fecha y hora de realización no puede ser futura");
        }
        if (datos.observaciones() == null || datos.observaciones().isBlank()) {
            return null;
        }
        String observaciones = datos.observaciones().strip();
        if (observaciones.length() > MAX_OBSERVACIONES) {
            throw new IllegalArgumentException(
                    "Las observaciones no pueden superar los " + MAX_OBSERVACIONES + " caracteres");
        }
        return observaciones;
    }

    /** La cita, su solicitud y su tipo de prueba; falla si la cita no es una prueba con solicitud válida. */
    private CitaDePrueba cargar(String idCita) {
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("Indique la cita de la prueba");
        }
        Cita cita = citas.buscarPorId(idCita.strip())
                .orElseThrow(() -> new IllegalArgumentException("Solo se puede registrar una prueba con cita asignada"));
        if (cita.getTipo() != TipoCita.PRUEBA_DIAGNOSTICA) {
            throw new IllegalArgumentException("La cita no es de una prueba diagnóstica");
        }
        SolicitudPruebaDiagnostica solicitud = solicitudes.buscarPorId(cita.getIdSolicitud())
                .orElseThrow(() -> new IllegalStateException("La cita no está vinculada a una solicitud de prueba"));
        if (!solicitud.idPaciente().equals(cita.getIdPaciente())) {
            throw new IllegalStateException("La solicitud vinculada a la cita es de otro paciente");
        }
        TipoPrueba tipo = catalogo.buscarPorCodigo(solicitud.codigoTipoPrueba())
                .orElseThrow(() -> new IllegalStateException("El tipo de prueba de la solicitud no está en el catálogo"));
        return new CitaDePrueba(cita, solicitud, tipo);
    }

    private static void comprobarEstado(CitaDePrueba prueba) {
        EstadoCita estado = prueba.cita().getEstado();
        if (estado == EstadoCita.REALIZADA) {
            throw new IllegalStateException("La realización de esta cita ya está registrada");
        }
        if (estado == EstadoCita.CANCELADA) {
            throw new IllegalStateException("La cita está cancelada");
        }
        EstadoSolicitud estadoSolicitud = prueba.solicitud().estado();
        if (estadoSolicitud != EstadoSolicitud.PENDIENTE && estadoSolicitud != EstadoSolicitud.CITADA) {
            throw new IllegalStateException("La solicitud de la prueba no se puede realizar; está " + estadoSolicitud);
        }
    }

    private static void comprobarRequisitos(CitaDePrueba prueba, DatosRealizacion datos) {
        if (datos.fechaHora().toLocalDate().isBefore(prueba.cita().getFechaHora().toLocalDate())) {
            throw new IllegalArgumentException("La prueba no puede realizarse antes del día de su cita");
        }
        RequisitosPrueba requisitos = prueba.tipo().requisitos();
        if (!requisitos.preparacionPrevia().isBlank() && !datos.preparacionConfirmada()) {
            throw new IllegalArgumentException("Confirme la preparación previa del paciente: "
                    + requisitos.preparacionPrevia());
        }
        if (requisitos.requiereConsentimiento() && !datos.consentimientoConfirmado()) {
            throw new IllegalArgumentException("Confirme que el paciente ha firmado el consentimiento informado");
        }
    }

    private ResultadoRealizacion resultado(CitaDePrueba prueba) {
        Cita cita = prueba.cita();
        TipoPrueba tipo = prueba.tipo();
        return new ResultadoRealizacion(cita.getId(), cita.getFechaHora(), cita.getIdSalaOEquipo(), tipo.codigo(),
                tipo.nombre(), tipo.requisitos().preparacionPrevia(), tipo.requisitos().requiereConsentimiento(),
                cita.getEstado(), prueba.solicitud().estado(), realizaciones.buscarPorCita(cita.getId()).orElse(null));
    }

    private record CitaDePrueba(Cita cita, SolicitudPruebaDiagnostica solicitud, TipoPrueba tipo) {
    }
}
