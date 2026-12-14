package es.uclm.esi.iso2.servidor.paciente.encuestas;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
import es.uclm.esi.iso2.servidor.paciente.IControlAccesoPaciente;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;

/**
 * Lógica del CU09 (D-57). Lee los modelos compartidos de citas, solicitudes, realizaciones y catálogo sin cambiarlos
 * y guarda las respuestas en su propio registro.
 *
 * <p>Una prueba realizada es, como en el CU07 (D-20, D-39), una cita de prueba diagnóstica en estado
 * {@code REALIZADA}; su fecha es la que registró el médico al realizarla y, si no hay registro, la de la cita. Las
 * consultas médicas no tienen encuesta.</p>
 *
 * <p>Orden de las comprobaciones: paciente autorizado, datos (prueba, puntuación de 1 a 5 y comentario de hasta
 * {@value #MAX_COMENTARIO} caracteres), prueba del paciente, cita de prueba diagnóstica, prueba realizada y sin
 * respuesta. Comprobar que no hay respuesta y guardarla se hace bloqueando el registro de encuestas.</p>
 */
public class EncuestaSatisfaccionServiceImpl implements IEncuestaSatisfaccionService {

    /** Longitud máxima del comentario, igual que los motivos del CU03, el CU04 y el CU26. */
    public static final int MAX_COMENTARIO = 500;
    /** Nombre que se muestra si no se puede saber el tipo de la prueba, como en el CU07. */
    static final String PRUEBA_SIN_TIPO = "Prueba diagnóstica";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final IControlAccesoPaciente controlAcceso;
    private final ICitaRepository citas;
    private final ISolicitudRepository solicitudes;
    private final ICatalogoPruebas catalogo;
    private final IRealizacionRepository realizaciones;
    private final IEncuestaRepository encuestas;
    private final Clock reloj;

    public EncuestaSatisfaccionServiceImpl(IControlAccesoPaciente controlAcceso, ICitaRepository citas,
                                           ISolicitudRepository solicitudes, ICatalogoPruebas catalogo,
                                           IRealizacionRepository realizaciones, IEncuestaRepository encuestas,
                                           Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.catalogo = Objects.requireNonNull(catalogo, "El catálogo de pruebas es obligatorio");
        this.realizaciones = Objects.requireNonNull(realizaciones, "El repositorio de realizaciones es obligatorio");
        this.encuestas = Objects.requireNonNull(encuestas, "El registro de encuestas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoEncuestas consultarEncuestas(String idPaciente) {
        autorizar(idPaciente);
        List<PruebaEncuesta> pruebas = citas.buscarPorPaciente(idPaciente).stream()
                .filter(EncuestaSatisfaccionServiceImpl::esPruebaRealizada)
                .map(cita -> resumen(cita, encuestas.buscarPorPrueba(cita.getId()).orElse(null)))
                .sorted(Comparator.comparing(PruebaEncuesta::fechaRealizacion).reversed()
                        .thenComparing(PruebaEncuesta::idPrueba))
                .toList();
        return new ResultadoEncuestas(idPaciente, pruebas);
    }

    @Override
    public ResultadoRespuestaEncuesta responder(String idPaciente, DatosEncuesta datos) {
        // 1. Solo un paciente identificado
        autorizar(idPaciente);
        // 2. Datos completos y válidos
        if (datos == null) {
            throw new IllegalArgumentException("Indique la prueba que valora y su puntuación.");
        }
        if (datos.idPrueba() == null || datos.idPrueba().isBlank()) {
            throw new IllegalArgumentException("Indique la prueba que valora.");
        }
        Integer puntuacion = datos.puntuacion();
        if (puntuacion == null || puntuacion < EncuestaSatisfaccion.PUNTUACION_MINIMA
                || puntuacion > EncuestaSatisfaccion.PUNTUACION_MAXIMA) {
            throw new IllegalArgumentException("Puntúe la prueba de " + EncuestaSatisfaccion.PUNTUACION_MINIMA
                    + " a " + EncuestaSatisfaccion.PUNTUACION_MAXIMA + ".");
        }
        String comentario = datos.comentario() == null || datos.comentario().isBlank() ? null
                : datos.comentario().strip();
        if (comentario != null && comentario.length() > MAX_COMENTARIO) {
            throw new IllegalArgumentException("El comentario no puede superar los " + MAX_COMENTARIO + " caracteres.");
        }
        synchronized (encuestas) {
            // 3. La prueba es suya: una que no existe y una de otro paciente dan el mismo error (D-39)
            Cita cita = citas.buscarPorId(datos.idPrueba().strip())
                    .filter(c -> idPaciente.equals(c.getIdPaciente()))
                    .orElseThrow(() -> new SecurityException("La prueba no existe o no es suya."));
            // 4. Es una prueba realizada y sin respuesta
            if (cita.getTipo() != TipoCita.PRUEBA_DIAGNOSTICA) {
                throw new IllegalArgumentException("La cita indicada es una consulta: solo se valoran las pruebas.");
            }
            if (cita.getEstado() != EstadoCita.REALIZADA) {
                throw new IllegalStateException("La prueba todavía no se ha realizado; podrá valorarla cuando se realice.");
            }
            Optional<EncuestaSatisfaccion> anterior = encuestas.buscarPorPrueba(cita.getId());
            if (anterior.isPresent()) {
                throw new IllegalStateException("Ya valoró esta prueba el "
                        + anterior.get().respondidaEn().format(FECHA) + "; solo se admite una respuesta por prueba.");
            }
            EncuestaSatisfaccion encuesta = encuestas.anadir(new EncuestaSatisfaccion(cita.getId(), idPaciente,
                    puntuacion, comentario, LocalDateTime.now(reloj)));
            return new ResultadoRespuestaEncuesta(resumen(cita, encuesta),
                    "Gracias por su valoración. Ha quedado registrada.");
        }
    }

    private PruebaEncuesta resumen(Cita cita, EncuestaSatisfaccion encuesta) {
        return new PruebaEncuesta(cita.getId(), tipoDePrueba(cita), fechaRealizacion(cita),
                encuesta == null ? null : encuesta.puntuacion(),
                encuesta == null ? null : encuesta.comentario(),
                encuesta == null ? null : encuesta.respondidaEn());
    }

    private String tipoDePrueba(Cita cita) {
        return Optional.ofNullable(cita.getIdSolicitud())
                .flatMap(solicitudes::buscarPorId)
                .flatMap(solicitud -> catalogo.buscarPorCodigo(solicitud.codigoTipoPrueba()))
                .map(TipoPrueba::nombre)
                .orElse(PRUEBA_SIN_TIPO);
    }

    private LocalDateTime fechaRealizacion(Cita cita) {
        return realizaciones.buscarPorCita(cita.getId()).map(RegistroRealizacion::fechaHora)
                .orElse(cita.getFechaHora());
    }

    private static boolean esPruebaRealizada(Cita cita) {
        return cita.getTipo() == TipoCita.PRUEBA_DIAGNOSTICA && cita.getEstado() == EstadoCita.REALIZADA;
    }

    private void autorizar(String idPaciente) {
        if (!controlAcceso.esPaciente(idPaciente)) {
            throw new SecurityException("Solo un paciente identificado puede consultar y responder sus encuestas.");
        }
    }
}
