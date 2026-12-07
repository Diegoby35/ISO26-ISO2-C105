package es.uclm.esi.iso2.servidor.paciente;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Repositorio de fichas de paciente en memoria, la implementación definitiva del proyecto (D-10). Guarda
 * también qué médicos tienen a cargo a cada paciente (D-11), como {@link RegistroPacientesEnMemoria}; esa
 * relación no la cambia el CU23.
 *
 * <p>El acceso a las fichas está sincronizado: comprobar que el documento no se repite y guardar la ficha se
 * hace como una unidad, para que dos altas a la vez del mismo documento no creen dos fichas. Lo mismo con la
 * baja (CU24): dos bajas a la vez del mismo paciente solo registran una.
 */
public class PacienteRepositoryEnMemoria implements IPacienteRepository {

    private static final Comparator<FichaPaciente> POR_NOMBRE =
            Comparator.comparing(FichaPaciente::apellidos, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(FichaPaciente::nombre, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(FichaPaciente::idPaciente);

    private final Map<String, FichaPaciente> fichas = new HashMap<>();
    private final Map<String, BajaPaciente> bajas = new HashMap<>();
    private final IRegistroPacientes relacionesAsistenciales;

    /** @param medicosDePaciente para cada id de paciente, los ids de los médicos que lo tienen a cargo */
    public PacienteRepositoryEnMemoria(Map<String, Set<String>> medicosDePaciente) {
        this.relacionesAsistenciales = new RegistroPacientesEnMemoria(medicosDePaciente);
    }

    @Override
    public synchronized boolean existePaciente(String idPaciente) {
        return idPaciente != null && fichas.containsKey(idPaciente);
    }

    /** Solo cuenta la relación de un paciente que tiene ficha. */
    @Override
    public boolean esPacienteDelMedico(String idPaciente, String idMedico) {
        return existePaciente(idPaciente) && relacionesAsistenciales.esPacienteDelMedico(idPaciente, idMedico);
    }

    @Override
    public synchronized Optional<FichaPaciente> buscarPorId(String idPaciente) {
        return Optional.ofNullable(idPaciente).map(fichas::get);
    }

    @Override
    public synchronized List<FichaPaciente> buscarTodas() {
        return fichas.values().stream().sorted(POR_NOMBRE).toList();
    }

    @Override
    public synchronized List<FichaPaciente> buscarActivas() {
        return fichas.values().stream().filter(ficha -> !bajas.containsKey(ficha.idPaciente()))
                .sorted(POR_NOMBRE).toList();
    }

    @Override
    public synchronized Optional<BajaPaciente> buscarBaja(String idPaciente) {
        return Optional.ofNullable(idPaciente).map(bajas::get);
    }

    @Override
    public synchronized void darDeAlta(FichaPaciente ficha) {
        Objects.requireNonNull(ficha);
        if (fichas.containsKey(ficha.idPaciente())) {
            throw new IllegalStateException("Ya existe un paciente con ese identificador.");
        }
        comprobarDocumentoLibre(ficha);
        fichas.put(ficha.idPaciente(), ficha);
    }

    @Override
    public synchronized void modificar(FichaPaciente ficha) {
        Objects.requireNonNull(ficha);
        if (!fichas.containsKey(ficha.idPaciente())) {
            throw new IllegalArgumentException("No existe ningún paciente con ese identificador.");
        }
        if (bajas.containsKey(ficha.idPaciente())) {
            throw new IllegalStateException("El paciente está dado de baja y su ficha no se puede modificar.");
        }
        comprobarDocumentoLibre(ficha);
        fichas.put(ficha.idPaciente(), ficha);
    }

    @Override
    public synchronized void darDeBaja(BajaPaciente baja) {
        Objects.requireNonNull(baja);
        if (!fichas.containsKey(baja.idPaciente())) {
            throw new IllegalArgumentException("No existe ningún paciente con ese identificador.");
        }
        if (bajas.containsKey(baja.idPaciente())) {
            throw new IllegalStateException("El paciente ya está dado de baja.");
        }
        bajas.put(baja.idPaciente(), baja);
    }

    private void comprobarDocumentoLibre(FichaPaciente ficha) {
        fichas.values().stream()
                .filter(otra -> otra.documento().equals(ficha.documento())
                        && !otra.idPaciente().equals(ficha.idPaciente()))
                .findFirst()
                .ifPresent(otra -> {
                    throw new IllegalStateException(bajas.containsKey(otra.idPaciente())
                            ? "Ya existe un paciente dado de baja con ese DNI/NIE."
                            : "Ya existe otro paciente con ese DNI/NIE.");
                });
    }
}
