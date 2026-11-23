package es.uclm.esi.iso2.servidor.medico.informes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Lógica del CU18 (D-23). Cada operación comprueba, por este orden: que el usuario es un médico autorizado,
 * que la prueba es de un paciente a su cargo (D-11), los datos, que la prueba está realizada (CU20) y el
 * estado del informe. Solo guarda al final, así que una operación rechazada no cambia nada.
 *
 * <p><strong>Borradores del autor:</strong> el contenido de un borrador solo lo ve, lo modifica y lo firma el
 * médico que lo redacta. Otro médico con el paciente a su cargo ve la prueba y el informe vigente, y se le
 * avisa de que hay un borrador de otro médico; si intenta guardarlo o firmarlo, recibe un error de permisos.
 *
 * <p><strong>Atomicidad:</strong> cada operación que escribe comprueba la versión actual y guarda la nueva
 * bloqueando el repositorio de informes compartido ({@link #bloqueo()}), no este objeto. Así, dos peticiones
 * a la vez no crean dos borradores ni firman dos veces, aunque lleguen por instancias distintas del servicio
 * (o por el decorador de auditoría) sobre el mismo repositorio (D-23). Basta mientras los repositorios estén
 * en memoria en un solo proceso; con una base de datos haría falta una transacción o un bloqueo optimista,
 * como pide el RNF-08 para las citas.
 */
public class CreacionInformesServiceImpl implements ICreacionInformesService {

    private final IControlAccesoMedico controlAcceso;
    private final IRegistroPacientes registroPacientes;
    private final ICitaRepository citas;
    private final ISolicitudRepository solicitudes;
    private final ICatalogoPruebas catalogo;
    private final IRealizacionRepository realizaciones;
    private final IInformeRepository informes;
    private final Clock reloj;

    public CreacionInformesServiceImpl(IControlAccesoMedico controlAcceso, IRegistroPacientes registroPacientes,
                                       ICitaRepository citas, ISolicitudRepository solicitudes,
                                       ICatalogoPruebas catalogo, IRealizacionRepository realizaciones,
                                       IInformeRepository informes, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.registroPacientes = Objects.requireNonNull(registroPacientes);
        this.citas = Objects.requireNonNull(citas);
        this.solicitudes = Objects.requireNonNull(solicitudes);
        this.catalogo = Objects.requireNonNull(catalogo);
        this.realizaciones = Objects.requireNonNull(realizaciones);
        this.informes = Objects.requireNonNull(informes);
        this.reloj = Objects.requireNonNull(reloj);
    }

    /**
     * Objeto sobre el que se bloquean las operaciones que escriben: el repositorio de informes compartido.
     * Al bloquear el repositorio compartido, y no este objeto, el bloqueo vale para todas las instancias del
     * servicio que lo usen.
     */
    private Object bloqueo() {
        return informes;
    }

    @Override
    public ResultadoInforme consultarPrueba(String idMedico, String idCita) {
        String medico = comprobarMedico(idMedico);
        Cita cita = pruebaDelMedico(medico, idCita);
        return resultado(cargarRealizada(cita), medico, false);
    }

    @Override
    public ResultadoInforme guardarBorrador(String idMedico, DatosInforme datos) {
        String medico = comprobarMedico(idMedico);
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos del informe");
        }
        Cita cita = pruebaDelMedico(medico, datos.idCita());
        synchronized (bloqueo()) {
            Informe actual = actual(cita.getId());
            comprobarAutor(actual, medico);
            String hallazgos = texto(datos.hallazgos(), "hallazgos");
            String conclusion = texto(datos.conclusion(), "conclusión");
            String recomendaciones = texto(datos.recomendaciones(), "recomendaciones");
            Prueba prueba = cargarRealizada(cita);

            Informe borrador = actual == null
                    ? Informe.primerBorrador(nuevoId(), cita.getId(), prueba.solicitud().idSolicitud(),
                            cita.getIdPaciente(), hallazgos, conclusion, recomendaciones, medico, ahora())
                    : actual.conContenido(hallazgos, conclusion, recomendaciones, medico, ahora());
            informes.guardar(borrador);
            return resultado(prueba, medico, actual == null);
        }
    }

    @Override
    public ResultadoInforme firmarInforme(String idMedico, String idCita) {
        String medico = comprobarMedico(idMedico);
        Cita cita = pruebaDelMedico(medico, idCita);
        synchronized (bloqueo()) {
            Informe actual = actual(cita.getId());
            comprobarAutor(actual, medico);
            Prueba prueba = cargarRealizada(cita);
            if (actual == null) {
                throw new IllegalStateException("No hay ningún borrador que firmar; guarde primero el informe");
            }
            informes.guardar(actual.firmar(medico, ahora()));
            if (prueba.solicitud().estado() == EstadoSolicitud.REALIZADA) {
                solicitudes.guardar(prueba.solicitud().conEstado(EstadoSolicitud.INFORMADA));
            }
            return resultado(cargarRealizada(cita), medico, false);
        }
    }

    @Override
    public ResultadoInforme crearNuevaVersion(String idMedico, String idCita) {
        String medico = comprobarMedico(idMedico);
        Cita cita = pruebaDelMedico(medico, idCita);
        synchronized (bloqueo()) {
            Prueba prueba = cargarRealizada(cita);
            Informe actual = actual(cita.getId());
            if (actual == null) {
                throw new IllegalStateException("La prueba todavía no tiene informe");
            }
            informes.guardar(actual.nuevaVersion(nuevoId(), medico, ahora()));
            return resultado(prueba, medico, true);
        }
    }

    /**
     * Un borrador solo lo modifica o lo firma quien lo redacta (D-23). Es una comprobación de permisos, así que
     * va antes que los datos y el estado. Un informe firmado, o ninguno, no tiene autor que comprobar.
     */
    private static void comprobarAutor(Informe actual, String medico) {
        if (actual != null && !actual.firmado() && !actual.idMedico().equals(medico)) {
            throw new SecurityException("El borrador de este informe lo está redactando otro médico; "
                    + "solo él puede modificarlo o firmarlo");
        }
    }

    /** Lo primero de cada operación: no se procesa nada de quien no es médico. */
    private String comprobarMedico(String idMedico) {
        if (idMedico == null || idMedico.isBlank() || !controlAcceso.esMedicoAutorizado(idMedico.strip())) {
            throw new SecurityException("Solo un médico autorizado puede crear informes de pruebas");
        }
        return idMedico.strip();
    }

    /**
     * La cita de la prueba, si existe y su paciente está a cargo del médico. Se da el mismo error en los dos
     * casos para no revelar qué pruebas existen (D-11).
     */
    private Cita pruebaDelMedico(String medico, String idCita) {
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("Indique la cita de la prueba");
        }
        Cita cita = citas.buscarPorId(idCita.strip())
                .filter(c -> registroPacientes.esPacienteDelMedico(c.getIdPaciente(), medico))
                .orElseThrow(() -> new SecurityException(
                        "La prueba indicada no existe o no es de un paciente a su cargo"));
        if (cita.getTipo() != TipoCita.PRUEBA_DIAGNOSTICA) {
            throw new IllegalArgumentException("La cita no es de una prueba diagnóstica");
        }
        return cita;
    }

    /**
     * Solo se informa una prueba realizada, y los tres datos deben cuadrar entre sí (D-10, D-20): la cita
     * está REALIZADA, su registro del CU20 es de la misma solicitud y la solicitud está REALIZADA (o
     * INFORMADA, si ya tiene un informe firmado). Un estado incoherente se rechaza.
     */
    private Prueba cargarRealizada(Cita cita) {
        if (cita.getEstado() != EstadoCita.REALIZADA) {
            throw new IllegalStateException(
                    "Solo se puede informar una prueba realizada; la cita está " + cita.getEstado());
        }
        RegistroRealizacion realizacion = realizaciones.buscarPorCita(cita.getId())
                .orElseThrow(() -> new IllegalStateException("No consta el registro de la realización de la prueba"));
        SolicitudPruebaDiagnostica solicitud = solicitudes.buscarPorId(cita.getIdSolicitud())
                .orElseThrow(() -> new IllegalStateException("La cita no está vinculada a una solicitud de prueba"));
        if (!solicitud.idSolicitud().equals(realizacion.idSolicitud())) {
            throw new IllegalStateException("La realización registrada no corresponde a la solicitud de la cita");
        }
        if (solicitud.estado() != EstadoSolicitud.REALIZADA && solicitud.estado() != EstadoSolicitud.INFORMADA) {
            throw new IllegalStateException("La solicitud de la prueba no está realizada; está " + solicitud.estado());
        }
        TipoPrueba tipo = catalogo.buscarPorCodigo(solicitud.codigoTipoPrueba())
                .orElseThrow(() -> new IllegalStateException("El tipo de prueba de la solicitud no está en el catálogo"));
        return new Prueba(cita, solicitud, tipo, realizacion);
    }

    /** Un apartado vacío se guarda como null; uno demasiado largo es un dato no válido. */
    private static String texto(String valor, String apartado) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String texto = valor.strip();
        if (texto.length() > MAX_TEXTO) {
            throw new IllegalArgumentException(
                    "El apartado '" + apartado + "' no puede superar los " + MAX_TEXTO + " caracteres");
        }
        return texto;
    }

    private Informe actual(String idCita) {
        List<Informe> versiones = informes.buscarPorCita(idCita);
        return versiones.isEmpty() ? null : versiones.get(versiones.size() - 1);
    }

    /**
     * La prueba tal y como la ve este médico: si la versión actual es un borrador de otro médico, se quita de
     * la lista (no ve su contenido) y solo se indica quién lo redacta. {@code versionCreada} dice si la
     * operación acaba de crear una versión, para que el cliente lo avise y la auditoría lo trace sin tener que
     * leer el informe por su cuenta.
     */
    private ResultadoInforme resultado(Prueba prueba, String medico, boolean versionCreada) {
        Cita cita = prueba.cita();
        List<Informe> versiones = new ArrayList<>(informes.buscarPorCita(cita.getId()));
        String autorBorradorAjeno = null;
        Informe actual = versiones.isEmpty() ? null : versiones.get(versiones.size() - 1);
        if (actual != null && !actual.firmado() && !actual.idMedico().equals(medico)) {
            versiones.remove(versiones.size() - 1);
            autorBorradorAjeno = actual.idMedico();
        }
        return new ResultadoInforme(cita.getId(), cita.getIdPaciente(), cita.getFechaHora(), prueba.tipo().codigo(),
                prueba.tipo().nombre(), prueba.realizacion(), prueba.solicitud().estado(), versiones,
                autorBorradorAjeno, versionCreada);
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }

    private static String nuevoId() {
        return "INF-" + UUID.randomUUID();
    }

    private record Prueba(Cita cita, SolicitudPruebaDiagnostica solicitud, TipoPrueba tipo,
                          RegistroRealizacion realizacion) {
    }
}
