package es.uclm.esi.iso2.servidor.catalogo;

/**
 * Entrada del catálogo de tipos de prueba (D-06).
 * Solo incluye los atributos que hoy usa algún caso de uso; equipo/sala, duración o seguimiento
 * periódico se añadirán con los casos de uso de agenda y configuración que los necesiten.
 */
public record TipoPrueba(
        String codigo,
        String nombre,
        Modalidad modalidad,
        RequisitosPrueba requisitos) {
}
