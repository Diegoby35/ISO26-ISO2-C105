package es.uclm.esi.iso2.servidor.medico.incidencias;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Lógica del CU21 (D-35). Comprueba, por este orden, los permisos, los datos, la cita y si admite incidencias;
 * después guarda la incidencia con la fecha del reloj del servidor y el médico como autor.
 */
public class RegistroIncidenciasServiceImpl implements IRegistroIncidenciasService {

    static final String MOTIVO_CANCELADA = "La cita está cancelada: no se pueden registrar incidencias";
    static final String MOTIVO_NO_EMPEZADA =
            "La prueba todavía no ha empezado: solo se registran incidencias ocurridas durante la prueba";
    static final String MOTIVO_INCOHERENTE = "La cita y su solicitud no son coherentes: la solicitud está ";
    static final String MOTIVO_REALIZADA_FUTURA =
            "La cita figura como realizada, pero su día todavía no ha llegado: el estado no es coherente";
    static final String MOTIVO_REENVIO =
            "Esta incidencia ya se había registrado: el formulario se envió dos veces";
    static final String MENSAJE_SIN_CLAVE =
            "Falta el identificador de envío del formulario: vuelva a abrir la prueba";

    private final IControlAccesoMedico controlAcceso;
    private final ICitaRepository citas;
    private final ISolicitudRepository solicitudes;
    private final ICatalogoPruebas catalogo;
    private final IIncidenciaRepository incidencias;
    private final Clock reloj;

    public RegistroIncidenciasServiceImpl(IControlAccesoMedico controlAcceso, ICitaRepository citas,
                                          ISolicitudRepository solicitudes, ICatalogoPruebas catalogo,
                                          IIncidenciaRepository incidencias, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.citas = Objects.requireNonNull(citas);
        this.solicitudes = Objects.requireNonNull(solicitudes);
        this.catalogo = Objects.requireNonNull(catalogo);
        this.incidencias = Objects.requireNonNull(incidencias);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public ResultadoIncidencias consultarPrueba(String idMedico, String idCita) {
        comprobarPermisos(idMedico);
        return resultado(cargar(idCita), null);
    }

    /**
     * Comprobar si la cita admite incidencias y guardarla se hace como una unidad, bloqueando el repositorio de
     * citas compartido, como el CU20 (D-20): el CU20 no puede cambiar el estado de la cita entre la comprobación y
     * el alta (D-35). El identificador de envío se reserva justo antes de guardar: si la cita no admite la
     * incidencia, no se gasta y el médico puede volver a intentarlo con el mismo formulario; si falla el guardado,
     * se libera.
     */
    @Override
    public ResultadoIncidencias registrarIncidencia(String idMedico, DatosIncidencia datos) {
        comprobarPermisos(idMedico);
        String descripcion = validarDatos(datos);
        synchronized (citas) {
            PruebaDeCita prueba = cargar(datos.idCita());
            String motivo = motivoNoAnadir(prueba);
            if (motivo != null) {
                throw new IllegalStateException(motivo);
            }
            if (!incidencias.reservarClaveEnvio(datos.claveEnvio())) {
                throw new IllegalStateException(MOTIVO_REENVIO);
            }
            IncidenciaPrueba nueva;
            try {
                nueva = incidencias.anadir(prueba.cita().getId(), idMedico.strip(),
                        LocalDateTime.now(reloj), datos.tipo(), datos.gravedad(), descripcion);
            } catch (RuntimeException e) {
                // No se ha guardado nada: se libera el identificador para que el médico pueda reintentar (D-35)
                incidencias.liberarClaveEnvio(datos.claveEnvio());
                throw e;
            }
            return resultado(prueba, nueva.idIncidencia());
        }
    }

    private void comprobarPermisos(String idMedico) {
        if (idMedico == null || idMedico.isBlank() || !controlAcceso.esMedicoAutorizado(idMedico.strip())) {
            throw new SecurityException("Solo un médico autorizado puede registrar y consultar incidencias de una prueba");
        }
    }

    /** Comprueba los datos que no dependen de la cita y devuelve la descripción sin espacios en los extremos. */
    private static String validarDatos(DatosIncidencia datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos de la incidencia");
        }
        if (datos.tipo() == null) {
            throw new IllegalArgumentException("Indique el tipo de la incidencia");
        }
        if (datos.gravedad() == null) {
            throw new IllegalArgumentException("Indique la gravedad de la incidencia");
        }
        if (datos.descripcion() == null || datos.descripcion().isBlank()) {
            throw new IllegalArgumentException("Describa la incidencia");
        }
        String descripcion = datos.descripcion().strip();
        if (descripcion.length() > MAX_DESCRIPCION) {
            throw new IllegalArgumentException(
                    "La descripción no puede superar los " + MAX_DESCRIPCION + " caracteres");
        }
        if (datos.claveEnvio() == null || datos.claveEnvio().isBlank()) {
            throw new IllegalArgumentException(MENSAJE_SIN_CLAVE);
        }
        return descripcion;
    }

    /** La cita, su solicitud y su tipo de prueba; falla si la cita no es una prueba con solicitud válida. */
    private PruebaDeCita cargar(String idCita) {
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("Indique la cita de la prueba");
        }
        Cita cita = citas.buscarPorId(idCita.strip())
                .orElseThrow(() -> new IllegalArgumentException("La incidencia tiene que estar asociada a una cita existente"));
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
        return new PruebaDeCita(cita, solicitud, tipo);
    }

    /**
     * Por qué la cita no admite incidencias, o null si las admite. Solo se registran incidencias ocurridas
     * durante la prueba: la cita tiene que estar realizada o, si sigue programada, su hora tiene que haber
     * llegado según el reloj del servidor (la hora exacta de la cita ya cuenta). Además, la cita y su solicitud
     * tienen que ser coherentes, como en el CU20 (D-20): una cita programada, con una solicitud pendiente o citada,
     * y una realizada, con una solicitud realizada o informada. Una cita realizada cuyo día todavía no ha llegado
     * es incoherente: el CU20 no permite realizar una prueba antes del día de su cita (D-20), aunque sí antes de
     * su hora ese mismo día.
     */
    private String motivoNoAnadir(PruebaDeCita prueba) {
        EstadoCita cita = prueba.cita().getEstado();
        EstadoSolicitud solicitud = prueba.solicitud().estado();
        if (cita == EstadoCita.CANCELADA) {
            return MOTIVO_CANCELADA;
        }
        boolean coherente = cita == EstadoCita.REALIZADA
                ? solicitud == EstadoSolicitud.REALIZADA || solicitud == EstadoSolicitud.INFORMADA
                : solicitud == EstadoSolicitud.PENDIENTE || solicitud == EstadoSolicitud.CITADA;
        if (!coherente) {
            return MOTIVO_INCOHERENTE + solicitud;
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        LocalDateTime citada = prueba.cita().getFechaHora();
        if (cita != EstadoCita.REALIZADA && citada.isAfter(ahora)) {
            return MOTIVO_NO_EMPEZADA;
        }
        if (cita == EstadoCita.REALIZADA && citada.toLocalDate().isAfter(ahora.toLocalDate())) {
            return MOTIVO_REALIZADA_FUTURA;
        }
        return null;
    }

    /** @param registrada incidencia que se acaba de registrar; null al consultar */
    private ResultadoIncidencias resultado(PruebaDeCita prueba, String registrada) {
        Cita cita = prueba.cita();
        String motivo = motivoNoAnadir(prueba);
        return new ResultadoIncidencias(cita.getId(), prueba.solicitud().idSolicitud(), cita.getFechaHora(),
                cita.getIdSalaOEquipo(), prueba.tipo().codigo(), prueba.tipo().nombre(), cita.getEstado(),
                motivo == null, motivo, masRecientesPrimero(incidencias.buscarPorCita(cita.getId())), registrada,
                UUID.randomUUID().toString());
    }

    /**
     * De la más reciente a la más antigua. El repositorio las da en orden de registro; se invierte y se ordena de
     * forma estable por fecha, así que a igual fecha va primero la última registrada.
     */
    private static List<IncidenciaPrueba> masRecientesPrimero(List<IncidenciaPrueba> registradas) {
        List<IncidenciaPrueba> ordenadas = new ArrayList<>(registradas);
        Collections.reverse(ordenadas);
        ordenadas.sort(Comparator.comparing(IncidenciaPrueba::fechaRegistro).reversed());
        return ordenadas;
    }

    private record PruebaDeCita(Cita cita, SolicitudPruebaDiagnostica solicitud, TipoPrueba tipo) {
    }
}
