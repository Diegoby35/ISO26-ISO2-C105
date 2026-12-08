package es.uclm.esi.iso2.servidor.administracion.listaespera;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.listaespera.EntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.EstadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Implementación del servicio de gestión de la lista de espera (CU28, D-29).
 */
public class GestionListaEsperaServiceImpl implements IGestionListaEsperaService {

    private static final int MAX_OBSERVACIONES = 500;

    private final IControlAccesoAdministrativo controlAcceso;
    private final IListaEsperaRepository listaEsperaRepository;
    private final ISolicitudRepository solicitudRepository;
    private final IPacienteRepository pacienteRepository;
    private final Clock reloj;

    public GestionListaEsperaServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                         IListaEsperaRepository listaEsperaRepository,
                                         ISolicitudRepository solicitudRepository,
                                         IPacienteRepository pacienteRepository,
                                         Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.listaEsperaRepository = Objects.requireNonNull(listaEsperaRepository, "El repositorio de lista de espera es obligatorio");
        this.solicitudRepository = Objects.requireNonNull(solicitudRepository, "El repositorio de solicitudes es obligatorio");
        this.pacienteRepository = Objects.requireNonNull(pacienteRepository, "El repositorio de pacientes es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    public GestionListaEsperaServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                         IListaEsperaRepository listaEsperaRepository,
                                         ISolicitudRepository solicitudRepository,
                                         IPacienteRepository pacienteRepository) {
        this(controlAcceso, listaEsperaRepository, solicitudRepository, pacienteRepository, Clock.systemDefaultZone());
    }

    @Override
    public ResultadoListaEspera consultarListaEspera(String idAdministrativo, DatosFiltroListaEspera filtro) {
        validarPermisosAdministrativo(idAdministrativo);
        DatosFiltroListaEspera criterio = filtro == null ? DatosFiltroListaEspera.sinFiltros() : filtro;
        List<ResultadoEntradaListaEspera> filtradas = listaEsperaRepository.buscarActivas().stream()
                .filter(e -> coincideFiltro(e, criterio))
                .map(e -> ResultadoEntradaListaEspera.desde(e, null))
                .toList();
        return new ResultadoListaEspera(filtradas);
    }

    @Override
    public ResultadoEntradaListaEspera anadirEntrada(String idAdministrativo, DatosAltaListaEspera datos) {
        validarPermisosAdministrativo(idAdministrativo);
        if (datos == null) {
            throw new IllegalArgumentException("Los datos para incluir en la lista de espera son obligatorios");
        }
        String idPaciente = obligatorio(datos.idPaciente(), "El identificador del paciente es obligatorio");
        String idSolicitud = obligatorio(datos.idSolicitud(), "El identificador de la solicitud es obligatorio");
        if (datos.prioridad() == null) {
            throw new IllegalArgumentException("La prioridad es obligatoria");
        }
        String observaciones = limpiarObservaciones(datos.observaciones());

        FichaPaciente paciente = pacienteRepository.buscarPorId(idPaciente)
                .orElseThrow(() -> new IllegalArgumentException("No existe ningún paciente con el identificador indicado"));

        SolicitudPruebaDiagnostica solicitud = solicitudRepository.buscarPorId(idSolicitud)
                .orElseThrow(() -> new IllegalArgumentException("No existe ninguna solicitud con el identificador indicado"));

        if (!solicitud.idPaciente().equalsIgnoreCase(paciente.idPaciente())) {
            throw new IllegalArgumentException("La solicitud indicada no pertenece al paciente especificado");
        }

        if (solicitud.estado() != EstadoSolicitud.PENDIENTE) {
            throw new IllegalStateException("La solicitud no es elegible para lista de espera porque su estado es " + solicitud.estado());
        }

        if (listaEsperaRepository.buscarActivaPorSolicitud(solicitud.idSolicitud()).isPresent()) {
            throw new IllegalStateException("La solicitud ya cuenta con una entrada activa en la lista de espera");
        }

        String idEntrada = "LE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        EntradaListaEspera nueva = new EntradaListaEspera(
                idEntrada,
                paciente.idPaciente(),
                solicitud.idSolicitud(),
                solicitud.codigoTipoPrueba(),
                datos.prioridad(),
                observaciones,
                LocalDateTime.now(reloj),
                EstadoEntradaListaEspera.ACTIVA
        );
        listaEsperaRepository.guardar(nueva);
        return ResultadoEntradaListaEspera.desde(nueva, "Entrada añadida correctamente a la lista de espera");
    }

    @Override
    public ResultadoEntradaListaEspera retirarEntrada(String idAdministrativo, String idEntrada) {
        validarPermisosAdministrativo(idAdministrativo);
        String idLimpio = obligatorio(idEntrada, "El identificador de la entrada es obligatorio");

        EntradaListaEspera entrada = listaEsperaRepository.buscarPorId(idLimpio)
                .orElseThrow(() -> new IllegalArgumentException("No existe ninguna entrada en lista de espera con identificador: " + idLimpio));

        EntradaListaEspera retirada = entrada.retirar();
        listaEsperaRepository.guardar(retirada);
        return ResultadoEntradaListaEspera.desde(retirada, "Entrada retirada correctamente de la lista de espera");
    }

    @Override
    public ResultadoEntradaListaEspera modificarPrioridad(String idAdministrativo, String idEntrada,
                                                          Prioridad nuevaPrioridad, String motivoCambio) {
        validarPermisosAdministrativo(idAdministrativo);
        String idLimpio = obligatorio(idEntrada, "El identificador de la entrada es obligatorio");
        if (nuevaPrioridad == null) {
            throw new IllegalArgumentException("La prioridad es obligatoria");
        }
        String motivoLimpio = limpiarObservaciones(motivoCambio);

        EntradaListaEspera entrada = listaEsperaRepository.buscarPorId(idLimpio)
                .orElseThrow(() -> new IllegalArgumentException("No existe ninguna entrada en lista de espera con identificador: " + idLimpio));

        String observacionesFinales = motivoLimpio.isEmpty() ? entrada.observaciones() : motivoLimpio;
        EntradaListaEspera actualizada = entrada.conPrioridad(nuevaPrioridad, observacionesFinales);
        listaEsperaRepository.guardar(actualizada);
        return ResultadoEntradaListaEspera.desde(actualizada, "Prioridad modificada correctamente a " + nuevaPrioridad.name());
    }

    private void validarPermisosAdministrativo(String idAdministrativo) {
        if (idAdministrativo == null || idAdministrativo.isBlank() || !controlAcceso.esAdministrativo(idAdministrativo.strip())) {
            throw new SecurityException("Acceso denegado: se requieren credenciales de personal administrativo");
        }
    }

    private static boolean coincideFiltro(EntradaListaEspera entrada, DatosFiltroListaEspera filtro) {
        if (filtro.idPaciente() != null && !filtro.idPaciente().isBlank()
                && !entrada.idPaciente().equalsIgnoreCase(filtro.idPaciente().strip())) {
            return false;
        }
        if (filtro.codigoTipoPrueba() != null && !filtro.codigoTipoPrueba().isBlank()
                && !entrada.codigoTipoPrueba().equalsIgnoreCase(filtro.codigoTipoPrueba().strip())) {
            return false;
        }
        return filtro.prioridad() == null || entrada.prioridad() == filtro.prioridad();
    }

    private static String obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }

    private static String limpiarObservaciones(String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }
        String limpio = texto.strip();
        if (limpio.length() > MAX_OBSERVACIONES) {
            throw new IllegalArgumentException("Las observaciones no pueden superar los " + MAX_OBSERVACIONES + " caracteres");
        }
        return limpio;
    }
}
