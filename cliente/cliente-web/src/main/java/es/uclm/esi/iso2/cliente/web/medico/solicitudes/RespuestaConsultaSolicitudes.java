package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaGestionSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/** Resultado de CU15 para la vista web: solicitudes o un error del servidor. */
public record RespuestaConsultaSolicitudes(
        List<SolicitudPruebaDiagnostica> solicitudes, TipoError tipoError, String mensaje) {

    public static RespuestaConsultaSolicitudes correcta(List<SolicitudPruebaDiagnostica> solicitudes) {
        return new RespuestaConsultaSolicitudes(List.copyOf(solicitudes), null, null);
    }

    public static RespuestaConsultaSolicitudes error(TipoError tipo, String mensaje) {
        return new RespuestaConsultaSolicitudes(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return solicitudes != null;
    }
}
