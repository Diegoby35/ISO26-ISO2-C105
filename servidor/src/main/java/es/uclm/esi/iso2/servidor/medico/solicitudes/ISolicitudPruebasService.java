package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.util.List;

import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;

/** Contrato del servidor para el CU11 - Solicitud de pruebas diagnósticas. */
public interface ISolicitudPruebasService {

    /**
     * Registra una solicitud de prueba diagnóstica.
     *
     * @param idMedico médico autenticado que hace la petición
     * @param datos    datos de la solicitud
     * @return identificador, estado inicial (PENDIENTE) y requisitos de la prueba
     * @throws SecurityException        si el usuario no es un médico autorizado, o si el paciente
     *                                  no existe o no está a su cargo (el mismo error en los dos
     *                                  casos, para no revelar qué pacientes existen)
     * @throws IllegalArgumentException si faltan datos o el tipo de prueba no está en el catálogo
     */
    ResultadoSolicitud solicitarPrueba(String idMedico, DatosSolicitud datos);

    /** Tipos de prueba del catálogo, para que el médico elija uno en el formulario. */
    List<TipoPrueba> consultarCatalogo();
}
