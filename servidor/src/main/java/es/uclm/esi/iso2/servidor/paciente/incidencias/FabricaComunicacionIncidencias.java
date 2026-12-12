package es.uclm.esi.iso2.servidor.paciente.incidencias;

import java.time.Clock;
import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaPacienteRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPaciente;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.notificacion.AvisoAdmisionSimulado;
import es.uclm.esi.iso2.servidor.notificacion.IAvisoAdmision;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/**
 * Monta el servicio del CU08 (parte del paciente) con datos de ejemplo ficticios (D-08). Es el punto de entrada de
 * los clientes mientras la comunicación sea simulada (D-13).
 *
 * <p>El paciente de ejemplo es {@link #PACIENTE_EJEMPLO} (PAC-3, el mismo que en los demás casos de uso del
 * paciente) y tiene, a horas que no usan los datos de ejemplo de los demás casos de uso:</p>
 * <ul>
 *   <li>una consulta realizada hace 3 días ({@link #CONSULTA_PASADA}), con una incidencia abierta
 *       ({@link #INCIDENCIA_ABIERTA}) y otra que Admisión ya cerró ({@link #INCIDENCIA_CERRADA});</li>
 *   <li>una consulta dentro de 6 días ({@link #CONSULTA_FUTURA}), sin incidencias.</li>
 * </ul>
 * <p>Además, PAC-1 tiene una consulta, para probar que un paciente no comunica incidencias de las citas de otro.</p>
 */
public final class FabricaComunicacionIncidencias {

    public static final String PACIENTE_EJEMPLO = FabricaHistorialPruebas.PACIENTE_EJEMPLO;
    public static final String OTRO_PACIENTE_EJEMPLO = FabricaHistorialPruebas.OTRO_PACIENTE_EJEMPLO;
    public static final String CONSULTA_PASADA = "CITA-CU08-1";
    public static final String CONSULTA_FUTURA = "CITA-CU08-2";
    public static final String CITA_DE_OTRO_PACIENTE = "CITA-CU08-3";
    public static final String INCIDENCIA_ABIERTA = "INCP-CU08-1";
    public static final String INCIDENCIA_CERRADA = "INCP-CU08-2";

    private FabricaComunicacionIncidencias() {
    }

    public static IComunicacionIncidenciasService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new IncidenciaPacienteRepositoryEnMemoria(),
                FabricaHistorialPruebas.registroPacientesDeEjemplo(), new AvisoAdmisionSimulado(),
                Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe las citas compartidas (así el paciente puede comunicar incidencias también de las citas de
     * los demás casos de uso), el registro de incidencias que lee Admisión, el registro de pacientes del CU23, el aviso
     * a Admisión y el reloj.
     */
    public static IComunicacionIncidenciasService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                         IIncidenciaPacienteRepository incidencias,
                                                                         IRegistroPacientes pacientes,
                                                                         IAvisoAdmision avisoAdmision, Clock reloj) {
        guardarDatosDeEjemplo(citas, incidencias, reloj);
        return new ComunicacionIncidenciasServiceImpl(new ControlAccesoPacienteRegistrado(pacientes), citas,
                incidencias, avisoAdmision, reloj);
    }

    /** Guarda las citas y las incidencias de ejemplo; también lo usa la fábrica de la parte de Admisión. */
    public static void guardarDatosDeEjemplo(ICitaRepository citas, IIncidenciaPacienteRepository incidencias,
                                             Clock reloj) {
        if (incidencias.buscarPorId(INCIDENCIA_ABIERTA).isPresent()) {
            return;
        }
        LocalDate hoy = LocalDate.now(reloj);
        citas.guardar(new Cita(CONSULTA_PASADA, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-2", null,
                hoy.minusDays(3).atTime(12, 40), EstadoCita.REALIZADA));
        citas.guardar(new Cita(CONSULTA_FUTURA, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-2", null,
                hoy.plusDays(6).atTime(13, 20)));
        citas.guardar(new Cita(CITA_DE_OTRO_PACIENTE, OTRO_PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.plusDays(6).atTime(13, 50)));
        incidencias.anadir(IncidenciaPaciente.abierta(INCIDENCIA_ABIERTA, PACIENTE_EJEMPLO, CONSULTA_PASADA,
                TipoIncidenciaPaciente.RETRASO, "Me atendieron 50 minutos tarde y nadie avisó del retraso.",
                hoy.minusDays(2).atTime(10, 15)));
        incidencias.anadir(IncidenciaPaciente.abierta(INCIDENCIA_CERRADA, PACIENTE_EJEMPLO, CONSULTA_PASADA,
                        TipoIncidenciaPaciente.INFORMACION, "Nadie me dijo que tenía que traer mis informes anteriores.",
                        hoy.minusDays(3).atTime(15, 5))
                .cerrar(FabricaGestionCitasAdmin.ADMINISTRATIVO_EJEMPLO, "Hemos añadido ese aviso al mensaje de "
                        + "la cita para que no vuelva a pasar.",
                        hoy.minusDays(2).atTime(9, 30)));
    }
}
