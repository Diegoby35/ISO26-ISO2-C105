package es.uclm.esi.iso2.servidor.notificacion;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Avisos de informes en memoria (CU06, D-49). Seguro ante el temporizador y las peticiones web a la vez. */
public class AvisoInformeRepositoryEnMemoria implements IAvisoInformeRepository {

    private static final Comparator<AvisoInforme> MAS_RECIENTE_PRIMERO = Comparator
            .comparing(AvisoInforme::fechaEnvio).reversed()
            .thenComparing(AvisoInforme::idAviso);

    private final Map<String, AvisoInforme> avisos = new ConcurrentHashMap<>();

    @Override
    public boolean guardarSiNuevo(AvisoInforme aviso) {
        Objects.requireNonNull(aviso, "El aviso a guardar no puede ser nulo");
        return avisos.putIfAbsent(aviso.idAviso(), aviso) == null;
    }

    @Override
    public void guardar(AvisoInforme aviso) {
        Objects.requireNonNull(aviso, "El aviso a guardar no puede ser nulo");
        avisos.put(aviso.idAviso(), aviso);
    }

    @Override
    public Optional<AvisoInforme> buscarPorId(String idAviso) {
        return Optional.ofNullable(idAviso).map(avisos::get);
    }

    @Override
    public List<AvisoInforme> buscarPorPaciente(String idPaciente) {
        if (idPaciente == null) {
            return List.of();
        }
        return avisos.values().stream()
                .filter(a -> a.idPaciente().equals(idPaciente))
                .sorted(MAS_RECIENTE_PRIMERO)
                .toList();
    }
}
