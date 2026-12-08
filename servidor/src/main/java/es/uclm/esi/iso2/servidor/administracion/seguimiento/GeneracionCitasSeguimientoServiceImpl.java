package es.uclm.esi.iso2.servidor.administracion.seguimiento;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.necesidadcita.EstadoNecesidadCita;
import es.uclm.esi.iso2.servidor.necesidadcita.INecesidadCitaRepository;
import es.uclm.esi.iso2.servidor.necesidadcita.NecesidadCita;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;

/**
 * Lógica del CU13 (D-34). La revisión k (desde 0) de una prescripción vence en
 * {@code inicio + k · intervalo} (la misma regla que usa el CU12 para sus fechas previstas). Por cada revisión
 * vencida, y solo si la prescripción está activa y es válida, se guarda una necesidad con identificador
 * determinista; si ya existía, no se repite (sin duplicados por periodo). Las revisiones que aún no han vencido
 * no se generan, y tampoco más de las que fija la periodicidad.
 */
public class GeneracionCitasSeguimientoServiceImpl implements IGeneracionCitasSeguimientoService {

    private static final String SIN_PERMISOS =
            "Solo el personal administrativo autorizado puede usar la generación de citas de seguimiento.";

    private final IControlAccesoAdministrativo controlAcceso;
    private final IPrescripcionSeguimientoRepository prescripciones;
    private final INecesidadCitaRepository necesidades;
    private final IRegistroPacientes registroPacientes;
    private final ICatalogoPruebas catalogo;
    private final Clock reloj;

    public GeneracionCitasSeguimientoServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                                 IPrescripcionSeguimientoRepository prescripciones,
                                                 INecesidadCitaRepository necesidades,
                                                 IRegistroPacientes registroPacientes,
                                                 ICatalogoPruebas catalogo,
                                                 Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.prescripciones = Objects.requireNonNull(prescripciones, "El repositorio de prescripciones es obligatorio");
        this.necesidades = Objects.requireNonNull(necesidades, "El repositorio de necesidades es obligatorio");
        this.registroPacientes = Objects.requireNonNull(registroPacientes, "El registro de pacientes es obligatorio");
        this.catalogo = Objects.requireNonNull(catalogo, "El catálogo es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoGeneracionSeguimiento generarNecesidadesVencidas() {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<PrescripcionSeguimiento> activas = prescripciones.buscarActivas();
        List<ResultadoNecesidadCita> nuevas = new ArrayList<>();
        int omitidas = 0;
        for (PrescripcionSeguimiento prescripcion : activas) {
            if (!esValida(prescripcion)) {
                omitidas++;
                continue;
            }
            generarVencidas(prescripcion, hoy, ahora, nuevas);
        }
        return new ResultadoGeneracionSeguimiento(activas.size(), omitidas, nuevas);
    }

    @Override
    public ResultadoGeneracionSeguimiento generarAhora(String idAdministrativo) {
        comprobarAdministrativo(idAdministrativo);
        return generarNecesidadesVencidas();
    }

    @Override
    public ResultadoNecesidadesCita consultarPendientes(String idAdministrativo) {
        comprobarAdministrativo(idAdministrativo);
        return new ResultadoNecesidadesCita(necesidades.buscarPendientes().stream()
                .map(ResultadoNecesidadCita::desde)
                .toList());
    }

    private void generarVencidas(PrescripcionSeguimiento prescripcion, LocalDate hoy, LocalDateTime ahora,
                                 List<ResultadoNecesidadCita> nuevas) {
        Periodicidad periodicidad = prescripcion.periodicidad();
        for (int k = 0; periodicidad.esIndefinida() || k < periodicidad.numeroRevisiones(); k++) {
            LocalDate fecha = periodicidad.unidad().sumar(prescripcion.fechaInicio(), (long) k * periodicidad.intervalo());
            if (fecha.isAfter(hoy)) {
                return;
            }
            NecesidadCita necesidad = new NecesidadCita(
                    NecesidadCita.idPara(prescripcion.idPrescripcion(), k + 1),
                    prescripcion.idPrescripcion(), prescripcion.idPaciente(), prescripcion.codigoTipoPrueba(),
                    k + 1, fecha, ahora, EstadoNecesidadCita.PENDIENTE);
            if (necesidades.guardarSiNueva(necesidad)) {
                nuevas.add(ResultadoNecesidadCita.desde(necesidad));
            }
        }
    }

    /** Válida: el paciente existe y el tipo de prueba sigue en el catálogo. */
    private boolean esValida(PrescripcionSeguimiento prescripcion) {
        return registroPacientes.existePaciente(prescripcion.idPaciente())
                && catalogo.buscarPorCodigo(prescripcion.codigoTipoPrueba()).isPresent();
    }

    private void comprobarAdministrativo(String idAdministrativo) {
        if (!controlAcceso.esAdministrativo(idAdministrativo)) {
            throw new SecurityException(SIN_PERMISOS);
        }
    }
}
