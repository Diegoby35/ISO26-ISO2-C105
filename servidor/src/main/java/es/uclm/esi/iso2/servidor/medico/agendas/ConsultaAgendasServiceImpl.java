package es.uclm.esi.iso2.servidor.medico.agendas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;

/**
 * Lógica del CU17: comprueba permisos, valida los filtros y lista las agendas disponibles que los
 * cumplen. El estado de cada hueco lo calcula el CU16 ({@link IGestionAgendasService#consultarAgenda}),
 * para que la regla esté en un único sitio (D-18); de la agenda de hoy solo se devuelven los huecos que aún
 * no han empezado (disponibilidad vigente). No guarda nada: es una consulta de solo lectura.
 */
public class ConsultaAgendasServiceImpl implements IConsultaAgendasService {

    private final IControlAccesoMedico controlAcceso;
    private final IAgendaRepository agendas;
    private final ICatalogoPruebas catalogoPruebas;
    private final IGestionAgendasService gestionAgendas;
    private final Clock reloj;

    public ConsultaAgendasServiceImpl(IControlAccesoMedico controlAcceso,
                                      IAgendaRepository agendas,
                                      ICatalogoPruebas catalogoPruebas,
                                      IGestionAgendasService gestionAgendas,
                                      Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.agendas = Objects.requireNonNull(agendas);
        this.catalogoPruebas = Objects.requireNonNull(catalogoPruebas);
        this.gestionAgendas = Objects.requireNonNull(gestionAgendas);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public ResultadoConsultaAgendas consultarAgendas(String idMedico, DatosConsultaAgendas datos) {
        // 1. Permisos: lo primero, para no procesar nada de quien no es médico (R7)
        if (estaVacio(idMedico) || !controlAcceso.esMedicoAutorizado(idMedico)) {
            throw new SecurityException("Solo un médico autorizado puede consultar las agendas de realización.");
        }
        // 2. Datos obligatorios y rango de fechas (de hoy en adelante, R2)
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la consulta son obligatorios.");
        }
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate desde = datos.desde() == null ? hoy : datos.desde();
        LocalDate hasta = datos.hasta();
        if (desde.isBefore(hoy)) {
            throw new IllegalArgumentException("No se pueden consultar agendas de días pasados.");
        }
        if (hasta != null && hasta.isBefore(desde)) {
            throw new IllegalArgumentException("La fecha hasta no puede ser anterior a la fecha desde.");
        }
        // 3. Tipo de prueba: la agenda no lo guarda, así que se traduce a su modalidad (D-18)
        Modalidad modalidadDelTipo = modalidadDelTipo(datos.codigoTipoPrueba());
        String sala = estaVacio(datos.idSalaOEquipo()) ? null : datos.idSalaOEquipo().strip();

        // 4. Agendas no realizadas (R1) que cumplen todos los filtros (R5), en el orden del repositorio (R3)
        // 5. Disponibilidad de cada una, calculada por el CU16 (R4)
        List<ResultadoAgenda> resultado = agendas.buscarNoRealizadas().stream()
                .filter(a -> !a.getFecha().isBefore(desde))
                .filter(a -> hasta == null || !a.getFecha().isAfter(hasta))
                .filter(a -> datos.modalidad() == null || a.getModalidad() == datos.modalidad())
                .filter(a -> modalidadDelTipo == null || a.getModalidad() == modalidadDelTipo)
                .filter(a -> sala == null || sala.equals(a.getIdSalaOEquipo()))
                .map(AgendaRealizacion::getId)
                .map(idAgenda -> gestionAgendas.consultarAgenda(idMedico, idAgenda))
                // 6. Disponibilidad vigente (CA2): de hoy solo cuentan los huecos que aún no han empezado, y
                // una agenda de hoy que ya ha terminado no aparece
                .map(agenda -> soloHuecosVigentes(agenda, LocalDateTime.now(reloj)))
                .filter(agenda -> !agenda.huecos().isEmpty())
                .toList();
        return new ResultadoConsultaAgendas(resultado);
    }

    /**
     * Quita de la agenda de hoy los huecos que ya han empezado: no se puede citar en ellos, así que no son
     * disponibilidad vigente. El hueco que empieza justo ahora sí cuenta. Las agendas de otros días no cambian.
     * Una agenda sin huecos libres pero con huecos futuros se sigue mostrando, con 0 libres (D-18).
     */
    private static ResultadoAgenda soloHuecosVigentes(ResultadoAgenda agenda, LocalDateTime ahora) {
        if (!agenda.fecha().equals(ahora.toLocalDate())) {
            return agenda;
        }
        List<HuecoAgenda> vigentes = agenda.huecos().stream()
                .filter(h -> !h.inicio().isBefore(ahora.toLocalTime()))
                .toList();
        return new ResultadoAgenda(agenda.idAgenda(), agenda.idSalaOEquipo(), agenda.modalidad(),
                agenda.idMedicoResponsable(), agenda.fecha(), vigentes, agenda.gestionable());
    }

    private Modalidad modalidadDelTipo(String codigoTipoPrueba) {
        if (estaVacio(codigoTipoPrueba)) {
            return null;
        }
        String codigo = codigoTipoPrueba.strip();
        return catalogoPruebas.buscarPorCodigo(codigo)
                .map(TipoPrueba::modalidad)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El tipo de prueba " + codigo + " no está en el catálogo."));
    }

    private static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
