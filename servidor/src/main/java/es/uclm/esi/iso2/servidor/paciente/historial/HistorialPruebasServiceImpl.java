package es.uclm.esi.iso2.servidor.paciente.historial;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.paciente.IControlAccesoPaciente;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;

/**
 * Implementación del CU07 sobre los modelos compartidos de citas, solicitudes, realizaciones e informes. No
 * escribe nada: solo lee (D-38).
 *
 * <p>Una prueba realizada es una cita de prueba diagnóstica en estado {@code REALIZADA} (D-20). Su fecha es la
 * que registró el médico al realizarla; si no hay registro, la de la cita. El tipo de prueba sale de la
 * solicitud de la cita y del catálogo. El resultado es el informe vigente: la última versión firmada (D-23).</p>
 *
 * <p>Orden de las comprobaciones: paciente autorizado, datos, prueba del paciente y prueba realizada.</p>
 */
public class HistorialPruebasServiceImpl implements IHistorialPruebasService {

    /** Nombre que se muestra si no se puede saber el tipo de la prueba (cita sin solicitud o fuera del catálogo). */
    static final String PRUEBA_SIN_TIPO = "Prueba diagnóstica";

    private static final Comparator<ResultadoPruebaRealizada> MAS_RECIENTE_PRIMERO = Comparator
            .comparing(ResultadoPruebaRealizada::fechaRealizacion).reversed()
            .thenComparing(ResultadoPruebaRealizada::idCita);

    private final IControlAccesoPaciente controlAcceso;
    private final ICitaRepository citas;
    private final ISolicitudRepository solicitudes;
    private final ICatalogoPruebas catalogo;
    private final IRealizacionRepository realizaciones;
    private final IInformeRepository informes;

    public HistorialPruebasServiceImpl(IControlAccesoPaciente controlAcceso, ICitaRepository citas,
                                       ISolicitudRepository solicitudes, ICatalogoPruebas catalogo,
                                       IRealizacionRepository realizaciones, IInformeRepository informes) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.catalogo = Objects.requireNonNull(catalogo, "El catálogo de pruebas es obligatorio");
        this.realizaciones = Objects.requireNonNull(realizaciones, "El repositorio de realizaciones es obligatorio");
        this.informes = Objects.requireNonNull(informes, "El repositorio de informes es obligatorio");
    }

    @Override
    public ResultadoHistorialPruebas consultarHistorial(String idPaciente) {
        autorizar(idPaciente);
        List<ResultadoPruebaRealizada> pruebas = citas.buscarPorPaciente(idPaciente).stream()
                .filter(HistorialPruebasServiceImpl::esPruebaRealizada)
                .map(this::resumen)
                .sorted(MAS_RECIENTE_PRIMERO)
                .toList();
        return new ResultadoHistorialPruebas(idPaciente, pruebas);
    }

    @Override
    public ResultadoDetallePrueba consultarPrueba(String idPaciente, String idCita) {
        autorizar(idPaciente);
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("Indique la prueba que quiere consultar.");
        }
        // Una prueba que no existe y una de otro paciente dan el mismo error, sin identificadores (D-23)
        Cita cita = citas.buscarPorId(idCita.strip())
                .filter(c -> idPaciente.equals(c.getIdPaciente()))
                .orElseThrow(() -> new SecurityException("La prueba no existe o no es suya."));
        if (cita.getTipo() != TipoCita.PRUEBA_DIAGNOSTICA) {
            throw new IllegalArgumentException("La cita indicada no es una prueba diagnóstica.");
        }
        if (cita.getEstado() != EstadoCita.REALIZADA) {
            throw new IllegalStateException(
                    "La prueba todavía no se ha realizado. Aparecerá en su historial cuando se realice.");
        }
        Optional<TipoPrueba> tipo = tipoDePrueba(cita);
        Optional<Informe> vigente = informeVigente(cita.getId());
        return new ResultadoDetallePrueba(cita.getId(), cita.getIdPaciente(),
                tipo.map(TipoPrueba::nombre).orElse(PRUEBA_SIN_TIPO), modalidad(tipo), fechaRealizacion(cita),
                vigente.map(Informe::idInforme).orElse(null), vigente.map(Informe::version).orElse(null),
                vigente.map(Informe::fechaFirma).orElse(null), vigente.map(Informe::hallazgos).orElse(null),
                vigente.map(Informe::conclusion).orElse(null), vigente.map(Informe::recomendaciones).orElse(null));
    }

    private void autorizar(String idPaciente) {
        if (!controlAcceso.esPaciente(idPaciente)) {
            throw new SecurityException("Solo un paciente identificado puede consultar su historial de pruebas.");
        }
    }

    private static boolean esPruebaRealizada(Cita cita) {
        return cita.getTipo() == TipoCita.PRUEBA_DIAGNOSTICA && cita.getEstado() == EstadoCita.REALIZADA;
    }

    private ResultadoPruebaRealizada resumen(Cita cita) {
        Optional<TipoPrueba> tipo = tipoDePrueba(cita);
        return new ResultadoPruebaRealizada(cita.getId(), tipo.map(TipoPrueba::nombre).orElse(PRUEBA_SIN_TIPO),
                modalidad(tipo), fechaRealizacion(cita), informeVigente(cita.getId()).isPresent());
    }

    private Optional<TipoPrueba> tipoDePrueba(Cita cita) {
        return Optional.ofNullable(cita.getIdSolicitud())
                .flatMap(solicitudes::buscarPorId)
                .flatMap(solicitud -> catalogo.buscarPorCodigo(solicitud.codigoTipoPrueba()));
    }

    private static String modalidad(Optional<TipoPrueba> tipo) {
        return tipo.map(TipoPrueba::modalidad).map(Enum::name).orElse(null);
    }

    private LocalDateTime fechaRealizacion(Cita cita) {
        return realizaciones.buscarPorCita(cita.getId()).map(RegistroRealizacion::fechaHora)
                .orElse(cita.getFechaHora());
    }

    /** Última versión firmada; los borradores no cuentan (D-23). */
    private Optional<Informe> informeVigente(String idCita) {
        return informes.buscarPorCita(idCita).stream()
                .filter(Informe::firmado)
                .max(Comparator.comparingInt(Informe::version));
    }
}
