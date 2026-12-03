package es.uclm.esi.iso2.servidor.actividad;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/** Implementación de {@link IRegistroActividad}: crea el evento con la hora del reloj y lo añade al registro. */
public class RegistroActividad implements IRegistroActividad {

    private final IEventoSistemaRepository registro;
    private final Clock reloj;

    public RegistroActividad(IEventoSistemaRepository registro, Clock reloj) {
        this.registro = Objects.requireNonNull(registro);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public EventoSistema registrar(String casoDeUso, String idUsuario, TipoEventoSistema tipo, String detalle,
                                   ResultadoEvento resultado) {
        EventoSistema evento = new EventoSistema("EVT-" + UUID.randomUUID(), LocalDateTime.now(reloj), idUsuario,
                tipo, casoDeUso, detalle, resultado);
        registro.anadir(evento);
        return evento;
    }
}
