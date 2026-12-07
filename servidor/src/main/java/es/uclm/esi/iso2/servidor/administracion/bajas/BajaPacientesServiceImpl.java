package es.uclm.esi.iso2.servidor.administracion.bajas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.paciente.BajaPaciente;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;

/**
 * Lógica del CU24: comprueba que es administrativo, valida los datos y registra la baja en el repositorio
 * compartido de pacientes, que conserva la ficha y deja de mostrarla entre los activos (D-37). Comprobar que el
 * paciente no estaba de baja y guardar la baja lo hace el repositorio como una unidad.
 */
public class BajaPacientesServiceImpl implements IBajaPacientesService {

    private final IPacienteRepository pacientes;
    private final IControlAccesoAdministrativo controlAcceso;
    private final Clock reloj;

    public BajaPacientesServiceImpl(IPacienteRepository pacientes, IControlAccesoAdministrativo controlAcceso,
                                    Clock reloj) {
        this.pacientes = Objects.requireNonNull(pacientes);
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public ResultadoPacientesActivos consultarPacientesActivos(String idAdministrativo, String filtro) {
        comprobarAdministrativo(idAdministrativo);
        List<ResumenPaciente> activos = pacientes.buscarActivas().stream()
                .filter(ficha -> ficha.coincideCon(filtro))
                .map(ResumenPaciente::de)
                .toList();
        return new ResultadoPacientesActivos(activos);
    }

    @Override
    public ResultadoBajaPaciente consultarPaciente(String idAdministrativo, String idPaciente) {
        comprobarAdministrativo(idAdministrativo);
        FichaPaciente ficha = buscarActivo(idPaciente);
        return new ResultadoBajaPaciente(ResumenPaciente.de(ficha), null, null, null);
    }

    @Override
    public ResultadoBajaPaciente darDeBaja(String idAdministrativo, DatosBaja datos) {
        // 1. Permisos antes que los datos (CA1)
        comprobarAdministrativo(idAdministrativo);
        // 2. Datos: paciente que existe y motivo válido
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos de la baja.");
        }
        FichaPaciente ficha = buscarActivo(datos.idPaciente());
        if (datos.motivo() == null) {
            throw new IllegalArgumentException("Indique el motivo de la baja.");
        }
        BajaPaciente baja = new BajaPaciente(ficha.idPaciente(), LocalDate.now(reloj), datos.motivo());
        // 3. El repositorio comprueba que no estaba de baja y la guarda, como una unidad (CA2)
        pacientes.darDeBaja(baja);
        return new ResultadoBajaPaciente(ResumenPaciente.de(ficha), baja.fecha(), baja.motivo(),
                "Paciente " + ficha.idPaciente() + " dado de baja. Su ficha se conserva y ya no sale entre los pacientes activos.");
    }

    private void comprobarAdministrativo(String idAdministrativo) {
        if (idAdministrativo == null || idAdministrativo.isBlank()
                || !controlAcceso.esAdministrativo(idAdministrativo.strip())) {
            throw new SecurityException("Solo el personal administrativo puede dar de baja a un paciente.");
        }
    }

    private FichaPaciente buscarActivo(String idPaciente) {
        if (idPaciente == null || idPaciente.isBlank()) {
            throw new IllegalArgumentException("Indique el paciente que quiere dar de baja.");
        }
        String id = idPaciente.strip();
        FichaPaciente ficha = pacientes.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe ningún paciente con ese identificador."));
        if (pacientes.buscarBaja(id).isPresent()) {
            throw new IllegalStateException("El paciente ya está dado de baja.");
        }
        return ficha;
    }
}
