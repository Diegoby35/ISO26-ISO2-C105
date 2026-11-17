package es.uclm.esi.iso2.servidor.paciente;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Repositorio en memoria compartido por los casos de uso que consultan o modifican pacientes. */
public class PacienteRepositoryEnMemoria implements IPacienteRepository {

    private final Map<String, FichaPaciente> fichas = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> medicosDePaciente = new ConcurrentHashMap<>();

    public PacienteRepositoryEnMemoria(Map<String, Set<String>> medicosDePaciente) {
        medicosDePaciente.forEach((idPaciente, medicos) ->
                this.medicosDePaciente.put(idPaciente, Set.copyOf(medicos)));
    }

    @Override
    public boolean existePaciente(String idPaciente) {
        return idPaciente != null
                && (fichas.containsKey(idPaciente) || medicosDePaciente.containsKey(idPaciente));
    }

    @Override
    public boolean esPacienteDelMedico(String idPaciente, String idMedico) {
        return idPaciente != null && idMedico != null
                && medicosDePaciente.getOrDefault(idPaciente, Set.of()).contains(idMedico);
    }

    @Override
    public Optional<FichaPaciente> buscarPorId(String idPaciente) {
        return Optional.ofNullable(idPaciente).map(fichas::get);
    }

    @Override
    public Optional<FichaPaciente> buscarPorDocumentoIdentidad(String documentoIdentidad) {
        if (documentoIdentidad == null || documentoIdentidad.isBlank()) {
            return Optional.empty();
        }
        String documentoNormalizado = documentoIdentidad.strip()
                .replace(" ", "").replace("-", "").toUpperCase(Locale.ROOT);
        return fichas.values().stream()
                .filter(ficha -> ficha.documentoIdentidad().equals(documentoNormalizado))
                .findFirst();
    }

    @Override
    public List<FichaPaciente> buscarTodos() {
        return fichas.values().stream()
                .sorted(Comparator.comparing(FichaPaciente::idPaciente))
                .toList();
    }

    @Override
    public synchronized FichaPaciente darAlta(FichaPaciente ficha) {
        validarFicha(ficha);
        if (fichas.containsKey(ficha.idPaciente())) {
            throw new IllegalStateException("Ya existe una ficha con ese identificador de paciente");
        }
        if (documentoEnUso(ficha.documentoIdentidad(), null)) {
            throw new IllegalStateException("Ya existe una ficha con ese documento de identidad");
        }
        fichas.put(ficha.idPaciente(), ficha);
        return ficha;
    }

    @Override
    public synchronized FichaPaciente actualizar(FichaPaciente ficha) {
        validarFicha(ficha);
        if (!fichas.containsKey(ficha.idPaciente())) {
            throw new IllegalArgumentException("No existe la ficha del paciente");
        }
        if (documentoEnUso(ficha.documentoIdentidad(), ficha.idPaciente())) {
            throw new IllegalStateException("Ya existe otra ficha con ese documento de identidad");
        }
        fichas.put(ficha.idPaciente(), ficha);
        return ficha;
    }

    private boolean documentoEnUso(String documento, String idExcluir) {
        return fichas.values().stream()
                .anyMatch(ficha -> !ficha.idPaciente().equals(idExcluir)
                        && ficha.documentoIdentidad().equalsIgnoreCase(documento));
    }

    private static void validarFicha(FichaPaciente ficha) {
        if (ficha == null) {
            throw new IllegalArgumentException("La ficha del paciente es obligatoria");
        }
    }
}
