package es.uclm.esi.iso2.cliente.web.comun;

import java.io.IOException;

import com.sun.net.httpserver.HttpExchange;

/**
 * Forma común del método {@code atender} de cada caso de uso ({@code XxxHttp::atender}): recibe la
 * petición y el controlador del caso de uso. Permite registrar cada caso de uso con una sola línea.
 *
 * @param <C> controlador del caso de uso
 */
@FunctionalInterface
public interface AtencionHttp<C> {

    void atender(HttpExchange intercambio, C controlador) throws IOException;
}
