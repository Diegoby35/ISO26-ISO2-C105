package es.uclm.esi.iso2.cliente.web.medico.consultainformes;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.medico.consultainformes.RespuestaConsulta.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.consultainformes.IConsultaInformesService;
import es.uclm.esi.iso2.servidor.medico.consultainformes.InformeConsultado;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResultadoImagenes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResumenInforme;

/**
 * Controlador del CU19 en el cliente web: llama al servicio del servidor y convierte sus excepciones en respuestas
 * que la vista sabe mostrar (D-17).
 */
public class ConsultaInformesControlador {

    private final IConsultaInformesService servicio;

    public ConsultaInformesControlador(IConsultaInformesService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaConsulta<List<ResumenInforme>> buscar(FormularioBusqueda formulario) {
        return llamar(() -> RespuestaConsulta.correcta(
                servicio.buscarInformes(formulario.idMedico(), formulario.filtro())));
    }

    public RespuestaConsulta<InformeConsultado> abrirInforme(String idMedico, String idCita) {
        return llamar(() -> RespuestaConsulta.correcta(servicio.consultarInforme(idMedico, idCita)));
    }

    public RespuestaConsulta<ResultadoImagenes> verImagenes(String idMedico, String idCita) {
        return llamar(() -> RespuestaConsulta.correcta(servicio.consultarImagenes(idMedico, idCita)));
    }

    public List<TipoPrueba> tiposDePrueba() {
        return servicio.tiposDePrueba();
    }

    private static <T> RespuestaConsulta<T> llamar(Supplier<RespuestaConsulta<T>> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaConsulta.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaConsulta.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaConsulta.error(TipoError.CONFLICTO, e.getMessage());
        }
    }
}
