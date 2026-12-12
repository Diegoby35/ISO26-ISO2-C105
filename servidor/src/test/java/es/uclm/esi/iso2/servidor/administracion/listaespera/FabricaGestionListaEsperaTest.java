package es.uclm.esi.iso2.servidor.administracion.listaespera;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU28 - FabricaGestionListaEspera")
class FabricaGestionListaEsperaTest {

    @Test
    @DisplayName("La fábrica monta el servicio con entradas de ejemplo y administrativo autorizado")
    void crearConDatosDeEjemplo() {
        // Preparar y Ejecutar
        IGestionListaEsperaService servicio = FabricaGestionListaEspera.crearConDatosDeEjemplo();
        ResultadoListaEspera lista = servicio.consultarListaEspera(FabricaGestionListaEspera.ADMINISTRATIVO_EJEMPLO, null);

        // Comprobar: ENTRADA_EJEMPLO_2 (URGENTE) debe ir antes que ENTRADA_EJEMPLO_1 (PREFERENTE)
        assertAll(
                () -> assertEquals(2, lista.entradas().size()),
                () -> assertEquals(FabricaGestionListaEspera.ENTRADA_EJEMPLO_2, lista.entradas().get(0).idEntrada()),
                () -> assertEquals(FabricaGestionListaEspera.ENTRADA_EJEMPLO_1, lista.entradas().get(1).idEntrada()));
    }

    @Test
    @DisplayName("poblarDatosDeEjemplo es idempotente si las solicitudes y entradas ya existen")
    void poblarDatosDeEjemploIdempotente() {
        // Preparar
        IListaEsperaRepository repoLista = new ListaEsperaRepositoryEnMemoria();
        ISolicitudRepository repoSolicitudes = new SolicitudRepositoryEnMemoria();
        Clock reloj = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);
        FabricaGestionListaEspera.poblarDatosDeEjemplo(repoLista, repoSolicitudes, reloj);

        // Ejecutar: segunda llamada con todos los datos ya presentes
        IGestionListaEsperaService servicio = FabricaGestionListaEspera.crearConDatosDeEjemplo(
                repoLista, repoSolicitudes, FabricaGestionPacientes.repositorioDeEjemplo(), reloj);

        // Comprobar
        assertAll(
                () -> assertEquals(3, repoSolicitudes.buscarPendientes().size()),
                () -> assertTrue(repoSolicitudes.buscarPorId("SOL-EJ-2").isPresent()),
                () -> assertEquals(2, servicio.consultarListaEspera(
                        FabricaGestionListaEspera.ADMINISTRATIVO_EJEMPLO, null).entradas().size()));
    }
}
