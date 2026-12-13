package es.uclm.esi.iso2.servidor.administrador.estadisticas;

/** Consulta agregada de las estadísticas globales del servicio (CU37). */
public interface IEstadisticasGlobalesService {

    ResultadoEstadisticasGlobales consultarEstadisticas(String idAdministrador);
}
