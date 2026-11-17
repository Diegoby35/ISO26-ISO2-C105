package es.uclm.esi.iso2.servidor.catalogo;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Catálogo de tipos de prueba en memoria. El proyecto no requiere persistencia, así que esta es
 * la implementación que usa el sistema. Los tipos de {@link #conDatosDeEjemplo()} son ficticios
 * (D-06): no son protocolos clínicos aprobados.
 */
public class CatalogoPruebasEnMemoria implements ICatalogoPruebas {

    private final Map<String, TipoPrueba> tipos = new LinkedHashMap<>();

    public CatalogoPruebasEnMemoria(Collection<TipoPrueba> tiposIniciales) {
        for (TipoPrueba tipo : tiposIniciales) {
            Objects.requireNonNull(tipo);
            tipos.put(tipo.codigo(), tipo);
        }
    }

    /** Catálogo con un tipo de prueba por cada modalidad del enunciado. */
    public static CatalogoPruebasEnMemoria conDatosDeEjemplo() {
        return new CatalogoPruebasEnMemoria(List.of(
                new TipoPrueba("RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA,
                        new RequisitosPrueba("", false, false, "Descartar embarazo")),
                new TipoPrueba("ECO-ABD", "Ecografía abdominal", Modalidad.ECOGRAFIA,
                        new RequisitosPrueba("Ayuno de 6 horas", false, false, "")),
                new TipoPrueba("MAMO", "Mamografía", Modalidad.MAMOGRAFIA, RequisitosPrueba.ninguno()),
                new TipoPrueba("TAC-ABD", "TAC abdominal con contraste", Modalidad.TAC,
                        new RequisitosPrueba("Ayuno de 6 horas", true, true,
                                "Comprobar alergia al contraste yodado")),
                new TipoPrueba("RM-RODILLA", "Resonancia magnética de rodilla", Modalidad.RESONANCIA,
                        new RequisitosPrueba("", false, true,
                                "Contraindicada con marcapasos o implantes metálicos"))));
    }

    @Override
    public Optional<TipoPrueba> buscarPorCodigo(String codigoTipoPrueba) {
        return Optional.ofNullable(codigoTipoPrueba).map(tipos::get);
    }

    @Override
    public List<TipoPrueba> listarTipos() {
        return List.copyOf(tipos.values());
    }
}
