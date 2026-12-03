package es.uclm.esi.iso2.servidor.administrador.actividad;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Set;

import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.IEventoSistemaRepository;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ControlAccesoAdministradorEnMemoria;

/**
 * Monta el servicio del CU34 con las implementaciones en memoria y eventos de ejemplo ficticios (D-08).
 * Es el punto de entrada que usan los clientes mientras la comunicación sea simulada (D-13).
 */
public final class FabricaAuditoriaSistema {

    /** El mismo administrador de ejemplo que en el CU33 y el CU35. */
    public static final String ADMINISTRADOR_EJEMPLO = "ADMIN-1";

    private FabricaAuditoriaSistema() {
    }

    public static IAuditoriaSistemaService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new EventoSistemaRepositoryEnMemoria(), Clock.systemDefaultZone());
    }

    /** Variante que recibe el registro de eventos y el reloj, para poder probarla con una fecha fija. */
    public static IAuditoriaSistemaService crearConDatosDeEjemplo(IEventoSistemaRepository eventos, Clock reloj) {
        LocalDateTime ahora = LocalDateTime.now(reloj).withSecond(0).withNano(0);
        // Actividad ficticia de los últimos días: sesiones de médicos y administrativos, cambios del
        // administrador y dos anomalías (un inicio de sesión fallido y un intento de consultar la auditoría).
        anadir(eventos, "EVT-EJ-1", ahora.minusDays(3).withHour(8).withMinute(0), "MED-1",
                TipoEventoSistema.INICIO_SESION, "SSO", "Inicio de sesión", ResultadoEvento.CORRECTO);
        anadir(eventos, "EVT-EJ-2", ahora.minusDays(3).withHour(9).withMinute(30), ADMINISTRADOR_EJEMPLO,
                TipoEventoSistema.CAMBIO_CONFIGURACION, "CU32", "Horario de citación modificado",
                ResultadoEvento.CORRECTO);
        anadir(eventos, "EVT-EJ-3", ahora.minusDays(2).withHour(10).withMinute(15), ADMINISTRADOR_EJEMPLO,
                TipoEventoSistema.CAMBIO_ROL, "CU33", "Rol de MED-2 cambiado a MEDICO", ResultadoEvento.CORRECTO);
        anadir(eventos, "EVT-EJ-4", ahora.minusDays(2).withHour(23).withMinute(50), "MED-2",
                TipoEventoSistema.INICIO_SESION, "SSO", "Credenciales no válidas", ResultadoEvento.DENEGADO);
        anadir(eventos, "EVT-EJ-5", ahora.minusDays(1).withHour(8).withMinute(5), "ADMVO-1",
                TipoEventoSistema.INICIO_SESION, "SSO", "Inicio de sesión", ResultadoEvento.CORRECTO);
        anadir(eventos, "EVT-EJ-6", ahora.minusDays(1).withHour(12).withMinute(0), "MED-2",
                TipoEventoSistema.CONSULTA_AUDITORIA, "CU35", "Consulta rechazada por permisos",
                ResultadoEvento.DENEGADO);
        anadir(eventos, "EVT-EJ-7", ahora.minusDays(1).withHour(15).withMinute(0), "MED-1",
                TipoEventoSistema.CIERRE_SESION, "SSO", "Cierre de sesión", ResultadoEvento.CORRECTO);
        return new AuditoriaSistemaServiceImpl(new ControlAccesoAdministradorEnMemoria(Set.of(ADMINISTRADOR_EJEMPLO)),
                eventos, new RegistroActividad(eventos, reloj));
    }

    private static void anadir(IEventoSistemaRepository eventos, String id, LocalDateTime fechaHora, String usuario,
                               TipoEventoSistema tipo, String casoDeUso, String detalle, ResultadoEvento resultado) {
        eventos.anadir(new EventoSistema(id, fechaHora, usuario, tipo, casoDeUso, detalle, resultado));
    }
}
