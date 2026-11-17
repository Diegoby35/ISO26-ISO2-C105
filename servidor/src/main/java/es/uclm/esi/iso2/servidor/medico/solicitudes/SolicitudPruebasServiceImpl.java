package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/** Lógica del CU11: comprueba permisos, valida los datos y registra la solicitud. */
public class SolicitudPruebasServiceImpl implements ISolicitudPruebasService {

    private final IControlAccesoMedico controlAcceso;
    private final IRegistroPacientes registroPacientes;
    private final ICatalogoPruebas catalogoPruebas;
    private final ISolicitudRepository repositorio;
    private final Clock reloj;

    public SolicitudPruebasServiceImpl(IControlAccesoMedico controlAcceso,
                                       IRegistroPacientes registroPacientes,
                                       ICatalogoPruebas catalogoPruebas,
                                       ISolicitudRepository repositorio,
                                       Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.registroPacientes = Objects.requireNonNull(registroPacientes);
        this.catalogoPruebas = Objects.requireNonNull(catalogoPruebas);
        this.repositorio = Objects.requireNonNull(repositorio);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public ResultadoSolicitud solicitarPrueba(String idMedico, DatosSolicitud datos) {
        // 1. Identidad y permisos: lo primero, para no procesar nada de quien no es médico
        if (estaVacio(idMedico) || !controlAcceso.esMedicoAutorizado(idMedico)) {
            throw new SecurityException("Solo un médico autorizado puede solicitar pruebas diagnósticas.");
        }
        // 2. Campos obligatorios
        validarCamposObligatorios(datos);

        // 3. Paciente: debe existir y estar a cargo del médico (D-05, D-11). Se da el mismo error en
        //    los dos casos para que un médico no pueda averiguar qué pacientes existen; los mensajes
        //    no incluyen identificadores de pacientes para que no acaben en los logs.
        if (!registroPacientes.existePaciente(datos.idPaciente())
                || !registroPacientes.esPacienteDelMedico(datos.idPaciente(), idMedico)) {
            throw new SecurityException("El paciente indicado no existe o no está a cargo de este médico.");
        }

        // 4. Tipo de prueba: debe estar en el catálogo
        TipoPrueba tipo = catalogoPruebas.buscarPorCodigo(datos.codigoTipoPrueba())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El tipo de prueba " + datos.codigoTipoPrueba() + " no está en el catálogo."));

        // 5. Registro vinculado a paciente, prescriptor y tipo de prueba, con estado inicial PENDIENTE
        SolicitudPruebaDiagnostica solicitud = new SolicitudPruebaDiagnostica(
                "SOL-" + UUID.randomUUID(),
                datos.idPaciente(),
                idMedico,
                tipo.codigo(),
                datos.indicacionClinica().strip(),
                datos.justificacion().strip(),
                datos.prioridad(),
                LocalDateTime.now(reloj),
                EstadoSolicitud.PENDIENTE);
        repositorio.guardar(solicitud);

        // 6. Confirmación al cliente, con los requisitos de la prueba para informar al paciente
        return new ResultadoSolicitud(solicitud.idSolicitud(), solicitud.estado(), tipo.requisitos());
    }

    @Override
    public List<TipoPrueba> consultarCatalogo() {
        return catalogoPruebas.listarTipos();
    }

    private static void validarCamposObligatorios(DatosSolicitud datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la solicitud son obligatorios.");
        }
        exigir(datos.idPaciente(), "paciente");
        exigir(datos.codigoTipoPrueba(), "tipo de prueba");
        exigir(datos.indicacionClinica(), "indicación clínica");
        exigir(datos.justificacion(), "justificación");
        if (datos.prioridad() == null) {
            throw new IllegalArgumentException("La prioridad es obligatoria (urgente, preferente u ordinaria).");
        }
    }

    private static void exigir(String valor, String campo) {
        if (estaVacio(valor)) {
            throw new IllegalArgumentException("El campo '" + campo + "' es obligatorio.");
        }
    }

    private static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
