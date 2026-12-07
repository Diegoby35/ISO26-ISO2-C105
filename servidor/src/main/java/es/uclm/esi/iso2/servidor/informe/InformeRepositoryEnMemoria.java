package es.uclm.esi.iso2.servidor.informe;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Informes guardados en memoria, como el resto de repositorios del servidor (D-10). */
public class InformeRepositoryEnMemoria implements IInformeRepository {

    private final Map<String, Informe> informes = new ConcurrentHashMap<>();

    @Override
    public void guardar(Informe informe) {
        Objects.requireNonNull(informe, "El informe a guardar no puede ser nulo");
        informes.put(informe.idInforme(), informe);
    }

    @Override
    public Optional<Informe> buscarPorId(String idInforme) {
        return Optional.ofNullable(idInforme).map(informes::get);
    }

    @Override
    public List<Informe> buscarPorCita(String idCita) {
        if (idCita == null) {
            return List.of();
        }
        return informes.values().stream()
                .filter(i -> i.idCita().equals(idCita))
                .sorted(Comparator.comparingInt(Informe::version))
                .toList();
    }

    @Override
    public List<Informe> buscarTodos() {
        return List.copyOf(informes.values());
    }
}
