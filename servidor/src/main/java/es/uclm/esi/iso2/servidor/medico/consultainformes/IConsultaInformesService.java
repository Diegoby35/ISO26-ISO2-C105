package es.uclm.esi.iso2.servidor.medico.consultainformes;

import java.util.List;

import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;

/**
 * CU19 - Consulta de informes e imágenes (D-40). El médico busca los informes de sus pacientes, abre uno y, desde
 * él, consulta el estudio de imagen asociado en el RIS/PACS.
 *
 * <p>Solo se muestra el informe <em>vigente</em> de cada prueba, es decir, su última versión firmada (D-23). Un
 * médico solo ve los informes de los pacientes que tiene a su cargo (D-11, D-23), aunque estén dados de baja
 * (D-37): la ficha se conserva y su historia se puede consultar.</p>
 *
 * <p>Errores: {@link SecurityException} si el usuario no es un médico autorizado o la prueba no es de un paciente
 * a su cargo; {@link IllegalArgumentException} si los datos no son válidos; {@link IllegalStateException} si la
 * prueba todavía no tiene un informe firmado.</p>
 */
public interface IConsultaInformesService {

    /**
     * Informes vigentes de los pacientes del médico que cumplen el filtro, de la prueba más reciente a la más
     * antigua.
     *
     * @param idMedico médico que consulta
     * @param filtro   paciente, intervalo de fechas de realización y tipo de prueba; todos opcionales
     * @return los informes encontrados (puede estar vacía)
     */
    List<ResumenInforme> buscarInformes(String idMedico, FiltroInformes filtro);

    /**
     * Abre el informe vigente de una prueba.
     *
     * @param idMedico médico que consulta
     * @param idCita   cita de la prueba
     * @return el informe vigente y sus datos
     */
    InformeConsultado consultarInforme(String idMedico, String idCita);

    /**
     * Consulta, desde el informe, el estudio de imagen de la prueba en el RIS/PACS. Si el PACS no responde o no
     * tiene el estudio, no es un error: el resultado lleva un aviso para el médico.
     *
     * @param idMedico médico que consulta
     * @param idCita   cita de la prueba
     * @return el informe y su estudio de imagen, o un aviso si no se puede mostrar
     */
    ResultadoImagenes consultarImagenes(String idMedico, String idCita);

    /** Tipos de prueba del catálogo, para el filtro (no son datos clínicos). */
    List<TipoPrueba> tiposDePrueba();
}
