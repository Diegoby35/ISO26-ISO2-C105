package es.uclm.esi.iso2.servidor.administracion.informes;

/**
 * CU31 - Informes operativos de ocupación, esperas y cancelaciones (RF31). El personal administrativo obtiene,
 * para un periodo y con filtros opcionales de médico y tipo de prueba, la carga de trabajo de los médicos, la
 * ocupación de las agendas, las citas atendidas frente a las canceladas, las esperas y las incidencias de las
 * pruebas (D-46).
 *
 * <p>Solo devuelve datos operativos agregados: ningún dato del paciente ni contenido clínico (CA4). Excepciones
 * estándar: {@link SecurityException} si el usuario no es administrativo e {@link IllegalArgumentException} si
 * los filtros no son válidos.</p>
 */
public interface IInformesOperativosService {

    /**
     * Genera el informe operativo.
     *
     * @param idAdministrativo usuario que lo pide (SSO simulado)
     * @param datos            periodo y filtros
     * @return el informe con los datos operativos del periodo
     */
    ResultadoInformeOperativo generarInforme(String idAdministrativo, DatosInformeOperativo datos);
}
