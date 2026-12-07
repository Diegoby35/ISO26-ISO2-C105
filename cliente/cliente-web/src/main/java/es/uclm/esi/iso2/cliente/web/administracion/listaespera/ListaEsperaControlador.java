package es.uclm.esi.iso2.cliente.web.administracion.listaespera;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.listaespera.RespuestaListaEspera.TipoError;
import es.uclm.esi.iso2.servidor.administracion.listaespera.DatosAltaListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.DatosFiltroListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.IGestionListaEsperaService;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Controlador del CU28 en el cliente web. Convierte el texto de la petición a los DTO del servidor,
 * llama a {@link IGestionListaEsperaService} y traduce las excepciones estándar a {@link TipoError} (D-13).
 */
public class ListaEsperaControlador {

    private final IGestionListaEsperaService servicio;

    public ListaEsperaControlador(IGestionListaEsperaService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de lista de espera es obligatorio");
    }

    public RespuestaListaEspera consultar(String idAdministrativo, String idPaciente,
                                          String codigoTipoPrueba, String prioridadTexto) {
        DatosFiltroListaEspera filtro = new DatosFiltroListaEspera(
                vacioANull(idPaciente),
                vacioANull(codigoTipoPrueba),
                aPrioridad(prioridadTexto));
        return llamar(() -> RespuestaListaEspera.conLista(servicio.consultarListaEspera(idAdministrativo, filtro)));
    }

    public RespuestaListaEspera anadir(String idAdministrativo, FormularioListaEspera formulario) {
        if (formulario == null) {
            return RespuestaListaEspera.error(TipoError.VALIDACION, "No se han recibido los datos del formulario.");
        }
        DatosAltaListaEspera datos = new DatosAltaListaEspera(
                vacioANull(formulario.idPaciente()),
                vacioANull(formulario.idSolicitud()),
                aPrioridad(formulario.prioridad()),
                vacioANull(formulario.observaciones()));
        return llamar(() -> RespuestaListaEspera.conEntrada(servicio.anadirEntrada(idAdministrativo, datos)));
    }

    public RespuestaListaEspera retirar(String idAdministrativo, String idEntrada) {
        return llamar(() -> RespuestaListaEspera.conEntrada(
                servicio.retirarEntrada(idAdministrativo, vacioANull(idEntrada))));
    }

    public RespuestaListaEspera modificarPrioridad(String idAdministrativo, String idEntrada,
                                                   String prioridadTexto, String motivo) {
        return llamar(() -> RespuestaListaEspera.conEntrada(
                servicio.modificarPrioridad(
                        idAdministrativo,
                        vacioANull(idEntrada),
                        aPrioridad(prioridadTexto),
                        vacioANull(motivo))));
    }

    private static RespuestaListaEspera llamar(Supplier<RespuestaListaEspera> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaListaEspera.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaListaEspera.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaListaEspera.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static Prioridad aPrioridad(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Prioridad.valueOf(texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
