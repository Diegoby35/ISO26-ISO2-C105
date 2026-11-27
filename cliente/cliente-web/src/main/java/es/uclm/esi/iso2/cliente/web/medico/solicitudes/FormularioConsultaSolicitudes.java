package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import java.util.Map;

/** Filtros de CU15 tal y como llegan del formulario web. */
public record FormularioConsultaSolicitudes(
        String idMedico, String filtroPaciente, String fechaInicio, String fechaFin, String estado) {

    public static FormularioConsultaSolicitudes desdeCampos(Map<String, String> campos) {
        return new FormularioConsultaSolicitudes(campos.get("idMedico"), campos.get("filtroPaciente"),
                campos.get("fechaInicio"), campos.get("fechaFin"), campos.get("estado"));
    }
}
