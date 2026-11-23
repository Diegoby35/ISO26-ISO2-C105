package es.uclm.esi.iso2.servidor.auditoria;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/** Implementación de {@link IAuditoriaClinica}: crea la traza con la hora del reloj y la añade al registro. */
public class AuditoriaClinica implements IAuditoriaClinica {

    private final IAccesoClinicoRepository registro;
    private final Clock reloj;

    public AuditoriaClinica(IAccesoClinicoRepository registro, Clock reloj) {
        this.registro = Objects.requireNonNull(registro);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public AccesoClinico registrar(String casoDeUso, String idUsuario, String idPaciente,
                                   TipoRecursoClinico recurso, String idRecurso,
                                   OperacionClinica operacion, ResultadoAcceso resultado) {
        AccesoClinico acceso = new AccesoClinico("ACC-" + UUID.randomUUID(), LocalDateTime.now(reloj), casoDeUso,
                idUsuario, idPaciente, recurso, idRecurso, operacion, resultado);
        registro.anadir(acceso);
        return acceso;
    }
}
