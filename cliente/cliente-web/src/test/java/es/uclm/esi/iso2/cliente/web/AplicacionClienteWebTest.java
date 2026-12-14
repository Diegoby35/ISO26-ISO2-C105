package es.uclm.esi.iso2.cliente.web;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

/**
 * Tests del arranque del cliente web: puerto, registro de las rutas de todos los casos de uso y datos
 * compartidos entre ellos. Levantan el servidor del JDK en un puerto libre de localhost.
 */
@DisplayName("Cliente web - Arranque y registro de los casos de uso")
class AplicacionClienteWebTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Nested
    @DisplayName("Puerto de arranque")
    class Puerto {

        @Test
        @DisplayName("sin argumentos usa el puerto por defecto")
        void porDefecto() {
            assertEquals(AplicacionClienteWeb.PUERTO_POR_DEFECTO, AplicacionClienteWeb.puerto(new String[] {}));
        }

        @Test
        @DisplayName("el primer argumento indica el puerto")
        void indicadoEnArgumento() {
            assertEquals(9090, AplicacionClienteWeb.puerto(new String[] {"9090"}));
        }

        @Test
        @DisplayName("ERR: un puerto no numérico se rechaza")
        void noNumerico() {
            assertThrows(NumberFormatException.class, () -> AplicacionClienteWeb.puerto(new String[] {"abc"}));
        }
    }

    @Nested
    @DisplayName("Servidor HTTP en un puerto libre")
    class Servidor {

        private final HttpClient cliente = HttpClient.newHttpClient();
        private HttpServer servidor;

        @BeforeEach
        void arrancar() throws IOException {
            servidor = AplicacionClienteWeb.iniciar(0, RELOJ);
        }

        @AfterEach
        void parar() {
            servidor.stop(0);
            AplicacionClienteWeb.detener();
        }

        private HttpResponse<String> get(String ruta) throws IOException, InterruptedException {
            return cliente.send(HttpRequest.newBuilder(uri(ruta)).GET().build(), HttpResponse.BodyHandlers.ofString());
        }

        private HttpResponse<String> post(String ruta, String cuerpo) throws IOException, InterruptedException {
            return cliente.send(HttpRequest.newBuilder(uri(ruta))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(cuerpo)).build(), HttpResponse.BodyHandlers.ofString());
        }

        private URI uri(String ruta) {
            return URI.create("http://localhost:" + servidor.getAddress().getPort() + ruta);
        }

        @Test
        @DisplayName("publica el inicio y la pantalla de cada caso de uso integrado")
        void rutasRegistradas() throws IOException, InterruptedException {
            // Ejecutar
            HttpResponse<String> inicio = get("/");
            HttpResponse<String> cu01 = get("/mis-citas");
            HttpResponse<String> cu02 = get("/confirmar-citas");
            HttpResponse<String> cu03 = get("/cambiar-citas");
            HttpResponse<String> cu04 = get("/cancelar-citas");
            HttpResponse<String> cu07 = get("/historial-pruebas");
            HttpResponse<String> cu08Paciente = get("/incidencias-paciente");
            HttpResponse<String> cu09 = get("/encuestas");
            HttpResponse<String> cu08Admision = get("/incidencias-admision");
            HttpResponse<String> cu11 = get("/solicitudes");
            HttpResponse<String> cu14 = get("/mis-solicitudes?idMedico=MED-1");
            HttpResponse<String> cu15 = get("/consulta-solicitudes?idMedico=MED-1");
            HttpResponse<String> cu16 = get("/agendas");
            HttpResponse<String> cu17 = get("/consulta-agendas");
            HttpResponse<String> cu18 = get("/informes");
            HttpResponse<String> cu19 = get("/consulta-informes");
            HttpResponse<String> cu20 = get("/realizacion");
            HttpResponse<String> cu22 = get("/estadisticas-solicitudes");
            HttpResponse<String> cu23 = get("/pacientes");
            HttpResponse<String> cu24 = get("/bajas");
            HttpResponse<String> cu25 = get("/citas");
            HttpResponse<String> cu26 = get("/cancelaciones");
            HttpResponse<String> cu28 = get("/lista-espera");
            HttpResponse<String> cu31 = get("/informes-operativos");
            HttpResponse<String> cu32 = get("/configuracion");
            HttpResponse<String> cu33 = get("/roles");
            HttpResponse<String> cu34 = get("/actividad?idAdministrador=ADMIN-1");
            HttpResponse<String> cu35 = get("/auditoria");
            HttpResponse<String> cu36 = get("/integraciones?idAdministrador=ADMIN-1");
            HttpResponse<String> cu37 = get("/estadisticas-globales?idAdministrador=ADMIN-1");
            HttpResponse<String> cu38 = get("/reportes-uso?idAdministrador=ADMIN-1");
            HttpResponse<String> desconocida = get("/desconocida");
            // Comprobar
            assertAll(
                    () -> assertTrue(inicio.body().contains("Radiodiagnóstico SESCAM")),
                    () -> assertTrue(cu01.body().contains("Mis citas")),
                    () -> assertTrue(cu02.body().contains("Confirmar mis citas")),
                    () -> assertTrue(cu03.body().contains("Pedir el cambio de una cita")),
                    () -> assertTrue(cu04.body().contains("Cancelar una cita")),
                    () -> assertTrue(cu07.body().contains("Mi historial de pruebas")),
                    () -> assertTrue(cu08Paciente.body().contains("Comunicar una incidencia")),
                    () -> assertTrue(cu09.body().contains("Valorar mis pruebas")),
                    () -> assertTrue(cu08Admision.body().contains("Incidencias comunicadas por los pacientes")),
                    () -> assertTrue(cu11.body().contains("Solicitar prueba diagnóstica")),
                    () -> assertTrue(cu14.body().contains("Mis solicitudes de pruebas")),
                    () -> assertTrue(cu15.body().contains("Consultar solicitudes de pruebas")),
                    () -> assertTrue(cu16.body().contains("Gestionar agenda de realización")),
                    () -> assertTrue(cu17.body().contains("Consultar agendas de realización")),
                    () -> assertTrue(cu18.body().contains("Crear el informe de una prueba")),
                    () -> assertTrue(cu19.body().contains("Consultar informes e imágenes")),
                    () -> assertTrue(cu20.body().contains("Registrar la realización de una prueba")),
                    () -> assertTrue(cu22.body().contains("Ver estadísticas")),
                    () -> assertTrue(cu23.body().contains("Ver los pacientes")),
                    () -> assertTrue(cu24.body().contains("Dar de baja a un paciente")),
                    () -> assertTrue(cu25.body().contains("Gestión de citas")),
                    () -> assertTrue(cu26.body().contains("Cancelar una cita")),
                    () -> assertTrue(cu28.body().contains("Consultar lista de espera")),
                    () -> assertTrue(cu31.body().contains("Generar informe")),
                    () -> assertTrue(cu32.body().contains("Configuración de parámetros del sistema")),
                    () -> assertTrue(cu33.body().contains("Roles y permisos")),
                    () -> assertTrue(cu34.body().contains("Auditoría de actividades del sistema")),
                    () -> assertTrue(cu34.body().contains("Credenciales no válidas")),
                    () -> assertTrue(cu35.body().contains("Auditoría de accesos a datos clínicos")),
                    () -> assertTrue(cu36.body().contains("Integración con los sistemas hospitalarios")),
                    () -> assertTrue(cu37.body().contains("Estadísticas globales del servicio")),
                    () -> assertTrue(inicio.body().contains("CU37 - Consultar estadísticas globales del servicio")),
                    () -> assertTrue(cu38.body().contains("Ver reporte")),
                    () -> assertEquals(200, cu33.statusCode()),
                    () -> assertEquals(404, desconocida.statusCode()));
        }

        @Test
        @DisplayName("CU36: un fallo de conexión sale como alerta y en la auditoría del CU34, y el CU19 pide las imágenes por su adaptador")
        void integracionesCu36() throws IOException, InterruptedException {
            // Ejecutar
            HttpResponse<String> imagenes = get("/consulta-informes/imagenes?idMedico=MED-1&idCita=CITA-CU19-1");
            HttpResponse<String> comprobar = post("/integraciones/comprobar", "idAdministrador=ADMIN-1");
            HttpResponse<String> auditoria = get("/actividad?idAdministrador=ADMIN-1&tipo=FALLO_INTEGRACION");
            HttpResponse<String> desactivar = post("/integraciones/conexion", "idAdministrador=ADMIN-1&sistema=RIS_PACS"
                    + "&direccion=https%3A%2F%2Fpacs.hospital-ejemplo.es%2Fdicomweb&estandar=DICOM&tiempoEspera=10");
            HttpResponse<String> sinPacs = get("/consulta-informes/imagenes?idMedico=MED-1&idCita=CITA-CU19-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(imagenes.body().contains("Posteroanterior (PA)")),
                    () -> assertTrue(comprobar.body().contains("No responde: Admisión.")),
                    () -> assertTrue(auditoria.body().contains("No se puede conectar con Admisión")),
                    () -> assertTrue(desactivar.body().contains("<td>Desactivada</td>")),
                    () -> assertFalse(sinPacs.body().contains("Posteroanterior (PA)")),
                    () -> assertTrue(sinPacs.body().contains("RIS/PACS")));
        }

        @Test
        @DisplayName("CU05 publica el buzón del paciente, sin botón para procesar, y no hay ruta para procesar a mano")
        void notificacionesCu05() throws IOException, InterruptedException {
            // Ejecutar
            HttpResponse<String> buzon = get("/notificaciones-citas?paciente=PAC-3");
            HttpResponse<String> instrucciones = get("/notificaciones-citas?paciente=PAC-3&cita=CITA-CU04-1");
            HttpResponse<String> leidaAjena = post("/notificaciones-citas/leida", "paciente=PAC-3&notificacion=NOTIF-X");
            // Comprobar
            assertAll(
                    () -> assertEquals(200, buzon.statusCode()),
                    () -> assertTrue(buzon.body().contains("Notificaciones y recordatorios de citas (CU05)")),
                    () -> assertFalse(buzon.body().contains("procesar")),
                    () -> assertTrue(instrucciones.body().contains("Instrucciones de preparación de la cita CITA-CU04-1")),
                    () -> assertTrue(leidaAjena.body().contains("No tiene ningún recordatorio con ese identificador.")));
        }

        @Test
        @DisplayName("CU08: la incidencia del paciente llega a Admisión, que la cierra; el paciente ve la respuesta y queda auditado (CU35)")
        void incidenciasCu08() throws IOException, InterruptedException {
            // Preparar: el formulario del paciente trae su identificador de envío y las citas compartidas
            String pagina = get("/incidencias-paciente?idPaciente=PAC-3").body();
            Matcher clave = Pattern.compile("name=\"claveEnvio\" value=\"([^\"]+)\"").matcher(pagina);
            assertTrue(clave.find());
            // Ejecutar
            HttpResponse<String> comunicar = post("/incidencias-paciente/comunicar", "idPaciente=PAC-3"
                    + "&idCita=CITA-CU08-2&tipo=INSTALACIONES&descripcion=No+funciona+el+ascensor&claveEnvio="
                    + clave.group(1));
            String bandeja = get("/incidencias-admision?idAdministrativo=ADMVO-1").body();
            Matcher nueva = Pattern.compile("name=\"idIncidencia\" value=\"(INCP-[0-9A-F]{8})\"").matcher(bandeja);
            assertTrue(nueva.find());
            HttpResponse<String> cerrar = post("/incidencias-admision/cerrar", "idAdministrativo=ADMVO-1&idIncidencia="
                    + nueva.group(1) + "&respuesta=Ya+est%C3%A1+arreglado");
            String despues = get("/incidencias-paciente?idPaciente=PAC-3").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-3").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(pagina.contains("<option value=\"CITA-CU03-1\">")),
                    () -> assertEquals(303, comunicar.statusCode()),
                    () -> assertTrue(bandeja.contains("Incidencias abiertas (2)")),
                    () -> assertTrue(bandeja.contains("No funciona el ascensor")),
                    () -> assertEquals(303, cerrar.statusCode()),
                    () -> assertTrue(despues.contains("<td>Cerrada</td><td>Ya está arreglado")),
                    () -> assertTrue(auditoria.contains("<td>PAC-3</td><td>CU08</td><td>CREAR</td>")),
                    () -> assertTrue(auditoria.contains("<td>ADMVO-1</td><td>CU08</td><td>MODIFICAR</td>")));
        }

        @Test
        @DisplayName("CU06 muestra al arrancar los avisos de los informes ya firmados, con enlace al informe del CU07")
        void avisosInformesCu06() throws IOException, InterruptedException {
            // Ejecutar
            HttpResponse<String> pac3 = get("/avisos-informes?idPaciente=PAC-3");
            String pac2 = get("/avisos-informes?idPaciente=PAC-2").body();
            String informe = get("/historial-pruebas/prueba?idPaciente=PAC-3&idCita=CITA-CU07-1").body();
            String ajeno = post("/avisos-informes/leido", "idPaciente=PAC-2&idAviso=AVISO-INF-CU07-2").body();
            String leido = post("/avisos-informes/leido", "idPaciente=PAC-3&idAviso=AVISO-INF-CU07-2").body();
            // Comprobar
            assertAll(
                    () -> assertEquals(200, pac3.statusCode()),
                    () -> assertTrue(pac3.body().contains("CU06 - Avisos de informes disponibles")),
                    () -> assertTrue(pac3.body().contains("Informe actualizado (versión 2)")),
                    () -> assertTrue(pac3.body().contains(
                            "href=\"/historial-pruebas/prueba?idPaciente=PAC-3&amp;idCita=CITA-CU07-1\"")),
                    () -> assertFalse(pac3.body().contains("Ecografía abdominal")),
                    () -> assertTrue(pac2.contains("Mamografía")),
                    () -> assertTrue(informe.contains("Granuloma calcificado")),
                    () -> assertTrue(ajeno.contains("El aviso no existe o no es suyo.")),
                    () -> assertTrue(leido.contains("Aviso marcado como leído.")),
                    () -> assertTrue(leido.contains("Leído")));
        }

        @Test
        @DisplayName("un informe que firma el médico (CU18) llega como aviso al paciente (CU06) y queda en la auditoría (CU35)")
        void informeFirmadoAvisadoYAuditado() throws IOException, InterruptedException {
            // Preparar: PAC-1 ya tiene el aviso de su informe de ejemplo del CU19; MED-1 firma el de la ecografía
            String antes = get("/avisos-informes?idPaciente=PAC-1").body();
            post("/informes/guardar", "idMedico=MED-1&idCita=CITA-EJ-6&hallazgos=Sin+hallazgos&conclusion=Normal"
                    + "&recomendaciones=Ninguna&accion=firmar");
            post("/informes/firmar", "idMedico=MED-1&idCita=CITA-EJ-6");
            // Ejecutar: la siguiente pasada del temporizador
            AplicacionClienteWeb.temporizadoresEnMarcha().avisosInformes().ejecutarUnaVez();
            String despues = get("/avisos-informes?idPaciente=PAC-1").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1").body();
            // Comprobar
            assertAll(
                    () -> assertFalse(antes.contains("idCita=CITA-EJ-6")),
                    () -> assertTrue(despues.contains("Ecografía abdominal")),
                    () -> assertTrue(despues.contains("idCita=CITA-EJ-6")),
                    () -> assertTrue(auditoria.contains("<td>SISTEMA</td><td>CU06</td><td>CREAR</td>")),
                    () -> assertTrue(auditoria.contains("<td>PAC-1</td><td>CU06</td><td>CONSULTAR</td>")));
        }

        @Test
        @DisplayName("arranca los temporizadores del CU13, del CU05 y del CU06 y detener() los para")
        void detenerParaLosTemporizadores() {
            // Preparar
            AplicacionClienteWeb.Temporizadores temporizadores = AplicacionClienteWeb.temporizadoresEnMarcha();
            assertAll(
                    () -> assertTrue(temporizadores.seguimiento().estaEnMarcha()),
                    () -> assertTrue(temporizadores.recordatorios().estaEnMarcha()),
                    () -> assertTrue(temporizadores.avisosInformes().estaEnMarcha()));
            // Ejecutar
            AplicacionClienteWeb.detener();
            // Comprobar
            assertAll(
                    () -> assertFalse(temporizadores.seguimiento().estaEnMarcha()),
                    () -> assertFalse(temporizadores.recordatorios().estaEnMarcha()),
                    () -> assertFalse(temporizadores.avisosInformes().estaEnMarcha()),
                    () -> assertEquals(null, AplicacionClienteWeb.temporizadoresEnMarcha()));
        }

        @Test
        @DisplayName("CU15 consulta las solicitudes del CU11 desde el repositorio compartido y audita la lectura")
        void consultaSolicitudesCompartidasYAuditadas() throws IOException, InterruptedException {
            String consulta = "/consulta-solicitudes?idMedico=MED-1";
            int antes = get(consulta).body().split("<tr>").length;
            post("/solicitudes", "idMedico=MED-1&idPaciente=PAC-1&codigoTipoPrueba=MAMO"
                    + "&indicacionClinica=Cribado&justificacion=Control&prioridad=ORDINARIA");
            String despues = get(consulta).body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1").body();
            assertAll(
                    () -> assertEquals(antes + 1, despues.split("<tr>").length),
                    () -> assertTrue(despues.contains("<td>PAC-1</td><td>MAMO</td>")),
                    () -> assertTrue(auditoria.contains("<td>MED-1</td><td>CU15</td><td>CONSULTAR</td>")));
        }

        @Test
        @DisplayName("una solicitud creada por el médico (CU11) aparece en su gestión de solicitudes (CU14)")
        void solicitudesCompartidasEntreCasosDeUso() throws IOException, InterruptedException {
            // Preparar: MED-1 tiene tres solicitudes de ejemplo
            String misSolicitudes = "/mis-solicitudes?idMedico=MED-1";
            int antes = get(misSolicitudes).body().split("<tr>").length;
            // Ejecutar
            HttpResponse<String> creada = post("/solicitudes", "idMedico=MED-1&idPaciente=PAC-1&codigoTipoPrueba=MAMO"
                    + "&indicacionClinica=Cribado&justificacion=Control&prioridad=ORDINARIA");
            String despues = get(misSolicitudes).body();
            // Comprobar
            assertAll(
                    () -> assertTrue(creada.body().contains("Solicitud registrada")),
                    () -> assertEquals(antes + 1, despues.split("<tr>").length));
        }

        @Test
        @DisplayName("una solicitud creada en el CU11 cuenta al momento en las estadísticas del médico (CU22), sin pacientes")
        void estadisticasDelMedicoEnTiempoReal() throws IOException, InterruptedException {
            // Preparar: el CU11 fecha las solicitudes con el reloj del sistema, así que se mira el día de hoy real;
            // puede haber mamografías de ejemplo de MED-1
            String hoy = LocalDate.now().toString();
            String filtros = "?idMedico=MED-1&desde=" + hoy + "&hasta=" + hoy + "&codigoTipoPrueba=MAMO";
            int antes = mamografiasSolicitadas(get("/estadisticas-solicitudes" + filtros).body());
            // Ejecutar
            post("/solicitudes", "idMedico=MED-1&idPaciente=PAC-1&codigoTipoPrueba=MAMO"
                    + "&indicacionClinica=Cribado&justificacion=Control&prioridad=ORDINARIA");
            String despues = get("/estadisticas-solicitudes" + filtros).body();
            HttpResponse<String> csv = get("/estadisticas-solicitudes/exportar" + filtros);
            // Comprobar
            assertAll(
                    () -> assertEquals(antes + 1, mamografiasSolicitadas(despues)),
                    () -> assertFalse(despues.contains("PAC-")),
                    () -> assertFalse(despues.contains("Cribado")),
                    () -> assertTrue(csv.headers().firstValue("Content-Type").orElse("").startsWith("text/csv")),
                    () -> assertFalse(csv.body().contains("PAC-")));
        }

        /** Columna «Solicitadas» de la fila de mamografías del CU22; 0 si no hay fila. */
        private static int mamografiasSolicitadas(String html) {
            String fila = "(MAMO)</td><td>MAMOGRAFIA</td><td>";
            int i = html.indexOf(fila);
            return i < 0 ? 0 : Integer.parseInt(html.substring(i + fila.length(), html.indexOf("</td>", i + fila.length())));
        }

        @Test
        @DisplayName("una prueba citada por el administrativo (CU25) ocupa el hueco de la agenda del médico (CU16)")
        void citasCompartidasEntreCasosDeUso() throws IOException, InterruptedException {
            // Preparar: AG-RX-1 es la agenda de mañana en SALA-RX-1, de 9:00 a 11:00
            String agenda = "/agendas?idMedico=MED-1&idAgenda=AG-RX-1";
            String antes = get(agenda).body();
            // Ejecutar
            HttpResponse<String> programada = post("/citas/programar", "idAdministrativo=ADMVO-1&idPaciente=PAC-2"
                    + "&tipoCita=PRUEBA_DIAGNOSTICA&idSalaOEquipo=SALA-RX-1&fechaHora=2026-11-17T10%3A00");
            String despues = get(agenda).body();
            // Comprobar
            assertAll(
                    () -> assertTrue(programada.body().contains("Cita programada correctamente")),
                    () -> assertTrue(antes.contains("Huecos libres: 7 / 8")),
                    () -> assertTrue(despues.contains("Huecos libres: 6 / 8")));
        }

        @Test
        @DisplayName("el informe operativo (CU31) agrega los datos de los demás CU sin mostrar pacientes y se exporta a CSV")
        void informeOperativoSinDatosDePacientes() throws IOException, InterruptedException {
            // Ejecutar: un mes alrededor del día de los tests (16/11/2026)
            String filtros = "?idAdministrativo=ADMVO-1&desde=2026-11-01&hasta=2026-12-15";
            String informe = get("/informes-operativos" + filtros).body();
            HttpResponse<String> csv = get("/informes-operativos/exportar" + filtros);
            // Comprobar
            assertAll(
                    () -> assertTrue(informe.contains("Carga de trabajo por médico")),
                    () -> assertTrue(informe.contains("<td>MED-1</td>")),
                    () -> assertTrue(informe.contains("Incidencias de las pruebas")),
                    () -> assertTrue(informe.contains("TECNICA")),
                    () -> assertFalse(informe.contains("PAC-")),
                    () -> assertTrue(csv.headers().firstValue("Content-Type").orElse("").startsWith("text/csv")),
                    () -> assertTrue(csv.body().contains("Carga por médico")),
                    () -> assertFalse(csv.body().contains("PAC-")));
        }

        @Test
        @DisplayName("el reporte de uso (CU38) agrega la actividad del CU34 y del CU35, se descarga y queda en la auditoría")
        void reporteDeUsoCompartidoYAuditado() throws IOException, InterruptedException {
            // Ejecutar: del 1 al 15/11/2026 (los datos de ejemplo del CU34 y el CU35 son de los días anteriores al 16/11)
            String filtros = "?idAdministrador=ADMIN-1&periodo=personalizado&desde=2026-11-01&hasta=2026-11-15";
            String reporte = get("/reportes-uso" + filtros).body();
            HttpResponse<String> csv = get("/reportes-uso/descargar" + filtros + "&formato=csv");
            HttpResponse<String> pdf = get("/reportes-uso/descargar" + filtros + "&formato=pdf");
            String auditoria = get("/actividad?idAdministrador=ADMIN-1&tipo=GENERACION_REPORTE").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(reporte.contains("Uso por tipo de usuario")),
                    () -> assertTrue(reporte.contains("<td>CU11</td>")),
                    () -> assertTrue(reporte.contains("<td>CU33</td>")),
                    () -> assertFalse(reporte.contains("PAC-")),
                    () -> assertFalse(reporte.contains("MED-")),
                    () -> assertTrue(csv.headers().firstValue("Content-Type").orElse("").startsWith("text/csv")),
                    () -> assertTrue(csv.body().contains("Uso por caso de uso")),
                    () -> assertEquals("application/pdf", pdf.headers().firstValue("Content-Type").orElse("")),
                    () -> assertTrue(pdf.body().startsWith("%PDF-1.4")),
                    () -> assertTrue(auditoria.contains("CU38")),
                    () -> assertTrue(auditoria.contains("descargado en PDF")));
        }

        @Test
        @DisplayName("una cita que cancela el paciente (CU04) la ve el administrativo (CU26) y queda en la auditoría (CU35)")
        void cancelacionDelPacienteCompartidaYAuditada() throws IOException, InterruptedException {
            // Ejecutar: PAC-3 cancela su consulta de ejemplo
            String cancelada = post("/cancelar-citas/solicitar",
                    "idPaciente=PAC-3&idCita=CITA-CU04-1&motivo=Viaje+de+trabajo").body();
            String administrativo = get("/cancelaciones?idAdministrativo=ADMVO-1&idPaciente=PAC-3").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-3").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(cancelada.contains("Su cita ha quedado cancelada")),
                    () -> assertTrue(administrativo.contains("CITA-CU04-1")),
                    () -> assertTrue(administrativo.contains("PAC-3 (paciente)")),
                    () -> assertTrue(administrativo.contains("Viaje de trabajo")),
                    () -> assertTrue(auditoria.contains("<td>PAC-3</td><td>CU04</td><td>MODIFICAR</td>")));
        }

        @Test
        @DisplayName("el paciente ve en sus citas (CU01) la que cancela (CU04) y las pruebas realizadas (CU07), y la consulta queda en la auditoría (CU35)")
        void citasDelPacienteCompartidasYAuditadas() throws IOException, InterruptedException {
            // Ejecutar: PAC-3 consulta sus citas, cancela una en el CU04 y vuelve a consultarlas
            String antes = get("/mis-citas?idPaciente=PAC-3").body();
            post("/cancelar-citas/solicitar", "idPaciente=PAC-3&idCita=CITA-CU04-1&motivo=Viaje+de+trabajo");
            String despues = get("/mis-citas?idPaciente=PAC-3").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-3").body();
            // Comprobar
            assertAll(
                    () -> assertEquals(numero(antes, "Próximas citas") - 1, numero(despues, "Próximas citas")),
                    () -> assertEquals(numero(antes, "Otras citas (canceladas o pasadas sin realizar)") + 1,
                            numero(despues, "Otras citas (canceladas o pasadas sin realizar)")),
                    () -> assertTrue(despues.contains("Radiografía de tórax")),
                    () -> assertTrue(auditoria.contains("<td>PAC-3</td><td>CU01</td><td>CONSULTAR</td><td>CITA</td>")));
        }

        @Test
        @DisplayName("el paciente confirma una cita (CU02), la ve confirmada en sus citas (CU01) y queda en la auditoría (CU35)")
        void confirmacionCompartidaConElCu01YAuditada() throws IOException, InterruptedException {
            // Ejecutar: PAC-3 ve sus citas, confirma su consulta del CU02 y vuelve a verlas
            String antes = get("/mis-citas?idPaciente=PAC-3").body();
            String confirmada = post("/confirmar-citas/confirmar", "idPaciente=PAC-3&cita-001=CITA-CU02-1").body();
            String despues = get("/mis-citas?idPaciente=PAC-3").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-3").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(confirmada.contains("Ha confirmado su cita")),
                    () -> assertEquals(confirmadas(antes) + 1, confirmadas(despues)),
                    () -> assertTrue(auditoria.contains("<td>PAC-3</td><td>CU02</td><td>MODIFICAR</td><td>CITA</td>")));
        }

        @Test
        @DisplayName("el paciente pide el cambio de una cita (CU03), que sigue igual en sus citas (CU01), y queda en la auditoría (CU35)")
        void solicitudDeCambioSinTocarLaCitaYAuditada() throws IOException, InterruptedException {
            // Ejecutar: PAC-3 pide el cambio de su consulta del CU03
            String antes = get("/mis-citas?idPaciente=PAC-3").body();
            String pedida = post("/cambiar-citas/solicitar", "idPaciente=PAC-3&idCita=CITA-CU03-1&motivo=Viaje"
                    + "&fecha1=2026-12-06&franja1=TARDE").body();
            String despues = get("/mis-citas?idPaciente=PAC-3").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-3").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(pedida.contains("Su solicitud de cambio ha quedado registrada")),
                    () -> assertEquals(numero(antes, "Próximas citas"), numero(despues, "Próximas citas")),
                    () -> assertTrue(auditoria.contains("<td>PAC-3</td><td>CU03</td><td>CREAR</td><td>CITA</td>")));
        }

        @Test
        @DisplayName("el paciente valora una prueba que ve en su historial (CU07), solo una vez, y queda en la auditoría (CU35)")
        void encuestaDeUnaPruebaDelHistorialYAuditada() throws IOException, InterruptedException {
            // Ejecutar: PAC-3 valora la radiografía del CU07 (CITA-CU07-1) e intenta valorarla otra vez
            String antes = get("/encuestas?idPaciente=PAC-3").body();
            String primera = post("/encuestas/responder", "idPaciente=PAC-3&idPrueba=CITA-CU07-1&puntuacion=4").body();
            String segunda = post("/encuestas/responder", "idPaciente=PAC-3&idPrueba=CITA-CU07-1&puntuacion=1").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-3").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(antes.contains("name=\"idPrueba\" value=\"CITA-CU07-1\"")),
                    () -> assertTrue(primera.contains("Gracias por su valoración")),
                    () -> assertTrue(segunda.contains("solo se admite una respuesta por prueba")),
                    () -> assertTrue(auditoria.contains("<td>PAC-3</td><td>CU09</td><td>CREAR</td><td>CITA</td>")));
        }

        /** Citas que la pantalla del CU01 muestra como confirmadas. */
        private int confirmadas(String html) {
            return html.split(" · Confirmada", -1).length - 1;
        }

        /** Número de citas que la pantalla del CU01 indica en el título de un bloque, por ejemplo "Próximas citas (2)". */
        private int numero(String html, String bloque) {
            Matcher m = Pattern.compile(Pattern.quote(bloque) + " \\((\\d+)\\)").matcher(html);
            assertTrue(m.find(), bloque);
            return Integer.parseInt(m.group(1));
        }

        @Test
        @DisplayName("el paciente ve en su historial (CU07) el informe vigente y la consulta queda en la auditoría (CU35)")
        void historialDelPacienteAuditado() throws IOException, InterruptedException {
            // Ejecutar: PAC-3 abre su radiografía, que tiene el informe corregido (versión 2)
            String historial = get("/historial-pruebas?idPaciente=PAC-3").body();
            String detalle = get("/historial-pruebas/prueba?idPaciente=PAC-3&idCita=CITA-CU07-1").body();
            String ajena = get("/historial-pruebas/prueba?idPaciente=PAC-3&idCita=CITA-CU07-5").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-3").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(historial.contains("Radiografía de tórax")),
                    () -> assertTrue(detalle.contains("versión 2, corregida")),
                    () -> assertTrue(ajena.contains("Sin permisos")),
                    () -> assertTrue(auditoria.contains("<td>PAC-3</td><td>CU07</td><td>CONSULTAR</td>")));
        }

        @Test
        @DisplayName("cancelar una cita (CU26) libera el hueco del médico para el CU25 y queda en la auditoría (CU35)")
        void cancelacionLiberaHuecoYSeAudita() throws IOException, InterruptedException {
            // Preparar: CITA-CU26-1 es la consulta de PAC-2 con MED-2 el 19/11 a las 9:30
            String nueva = "idAdministrativo=ADMVO-1&idPaciente=PAC-3&tipoCita=CONSULTA&idDoctor=MED-2"
                    + "&fechaHora=2026-11-19T09%3A30";
            String antes = post("/citas/programar", nueva).body();
            // Ejecutar
            String cancelada = post("/cancelaciones/cancelar", "idAdministrativo=ADMVO-1&idPaciente=PAC-2"
                    + "&idCita=CITA-CU26-1&motivo=Hueco+para+otro+paciente").body();
            String despues = post("/citas/programar", nueva).body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-2").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(antes.contains("El doctor ya tiene una cita activa asignada en ese horario")),
                    () -> assertTrue(cancelada.contains("Cita CITA-CU26-1 cancelada")),
                    () -> assertTrue(despues.contains("Cita programada correctamente")),
                    () -> assertTrue(auditoria.contains("<td>ADMVO-1</td><td>CU26</td><td>MODIFICAR</td>")));
        }

        @Test
        @DisplayName("un hueco que bloquea el médico en su agenda (CU16) deja de contar en la consulta (CU17)")
        void agendasCompartidasEntreCasosDeUso() throws IOException, InterruptedException {
            // Preparar: AG-RX-1 tiene 7 huecos libres de 8 (el de las 9:30 tiene una cita)
            String consulta = "/consulta-agendas?idMedico=MED-1&idSalaOEquipo=SALA-RX-1";
            String antes = get(consulta).body();
            // Ejecutar
            post("/agendas/bloquear", "idMedico=MED-1&idAgenda=AG-RX-1&hora=09%3A00&motivo=Revisi%C3%B3n");
            String despues = get(consulta).body();
            // Comprobar
            assertAll(
                    () -> assertTrue(antes.contains("<td>7 / 8</td>")),
                    () -> assertTrue(despues.contains("<td>6 / 8</td>")));
        }

        @Test
        @DisplayName("una prueba que registra el médico (CU20) aparece realizada en las citas (CU25) y en sus solicitudes (CU14)")
        void citasYSolicitudesCompartidasConLaRealizacion() throws IOException, InterruptedException {
            // Preparar: CITA-EJ-4 es una radiografía de PAC-1 citada ayer (15/11) por la solicitud SOL-EJ-5
            String detalle = "/citas/detalle?idAdministrativo=ADMVO-1&idCita=CITA-EJ-4";
            String antes = get(detalle).body();
            String solicitudesAntes = get("/mis-solicitudes?idMedico=MED-1").body();
            // Ejecutar
            HttpResponse<String> registrada = post("/realizacion/registrar",
                    "idMedico=MED-1&idCita=CITA-EJ-4&fechaHora=2026-11-15T09%3A20&observaciones=Sin+incidencias");
            String despues = get(detalle).body();
            String solicitudesDespues = get("/mis-solicitudes?idMedico=MED-1").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(registrada.body().contains("Realización registrada correctamente")),
                    () -> assertTrue(antes.contains("PROGRAMADA")),
                    () -> assertTrue(despues.contains("REALIZADA")),
                    () -> assertTrue(filaDe("SOL-EJ-5", solicitudesAntes).contains("CITADA")),
                    () -> assertTrue(filaDe("SOL-EJ-5", solicitudesDespues).contains("REALIZADA")));
        }

        @Test
        @DisplayName("un tipo de prueba que da de alta el administrador (CU32) se puede solicitar al momento (CU11)")
        void tipoDePruebaNuevoEnElCatalogo() throws IOException, InterruptedException {
            // Preparar
            String solicitud = "idMedico=MED-1&idPaciente=PAC-1&codigoTipoPrueba=ECO-PELV"
                    + "&indicacionClinica=Dolor&justificacion=Descartar+quiste&prioridad=ORDINARIA";
            String antes = post("/solicitudes", solicitud).body();
            // Ejecutar
            post("/configuracion/tipo-prueba", "idAdministrador=ADMIN-1&codigo=ECO-PELV&nombre=Ecograf%C3%ADa+p%C3%A9lvica"
                    + "&modalidad=ECOGRAFIA&preparacion=Vejiga+llena");
            String despues = post("/solicitudes", solicitud).body();
            // Comprobar
            assertAll(
                    () -> assertTrue(antes.contains("no está en el catálogo")),
                    () -> assertTrue(despues.contains("Solicitud registrada")),
                    () -> assertTrue(get("/solicitudes").body().contains("ECO-PELV")));
        }

        @Test
        @DisplayName("el horario de citación que cambia el administrador (CU32) se aplica a la siguiente cita (CU25)")
        void horarioDeCitacionAplicado() throws IOException, InterruptedException {
            // Preparar: el lunes 23 de noviembre de 2026 es día laborable en el horario de ejemplo
            String cita = "idAdministrativo=ADMVO-1&idPaciente=PAC-2&tipoCita=PRUEBA_DIAGNOSTICA"
                    + "&idSalaOEquipo=SALA-RX-1&fechaHora=2026-11-23T10%3A00";
            // Ejecutar: solo se cita los sábados
            post("/configuracion/horario", "idAdministrador=ADMIN-1&dia_SATURDAY=si&apertura=09%3A00&cierre=14%3A00");
            String rechazada = post("/citas/programar", cita).body();
            String aceptada = post("/citas/programar", cita.replace("2026-11-23", "2026-11-28")).body();
            // Comprobar
            assertAll(
                    () -> assertTrue(rechazada.contains("fuera del horario de citación")),
                    () -> assertTrue(aceptada.contains("Cita programada correctamente")));
        }

        @Test
        @DisplayName("un paciente modificado por el administrativo (CU23) lo siguen reconociendo el CU11 y el CU18, y queda auditado (CU35)")
        void pacienteModificado() throws IOException, InterruptedException {
            // Ejecutar
            String modificada = post("/pacientes/ficha", "idAdministrativo=ADMVO-1&idPaciente=PAC-1&documento=12345678Z"
                    + "&nombre=Ana+Mar%C3%ADa&apellidos=Ejemplo&fechaNacimiento=1980-01-01").body();
            String listado = get("/pacientes?idAdministrativo=ADMVO-1").body();
            String solicitud = post("/solicitudes", "idMedico=MED-1&idPaciente=PAC-1&codigoTipoPrueba=MAMO"
                    + "&indicacionClinica=Cribado&justificacion=Control&prioridad=ORDINARIA").body();
            String informe = get("/informes?idMedico=MED-1&idCita=CITA-EJ-6").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(modificada.contains("Datos del paciente PAC-1 modificados.")),
                    () -> assertTrue(listado.contains("<td>PAC-1</td><td>12345678Z</td><td>Ejemplo</td><td>Ana María</td>")),
                    () -> assertTrue(solicitud.contains("Solicitud registrada")),
                    () -> assertTrue(informe.contains("Guardar borrador")),
                    () -> assertTrue(auditoria.contains("<td>ADMVO-1</td><td>CU23</td><td>MODIFICAR</td><td>FICHA_PACIENTE</td>")));
        }

        @Test
        @DisplayName("un paciente dado de baja (CU24) deja de salir en el listado del CU23, su ficha se conserva y la baja queda auditada (CU35)")
        void pacienteDadoDeBaja() throws IOException, InterruptedException {
            // Ejecutar
            String baja = post("/bajas/confirmar", "idAdministrativo=ADMVO-1&idPaciente=PAC-2&motivo=Traslado").body();
            String listadoCu23 = get("/pacientes?idAdministrativo=ADMVO-1").body();
            String listadoCu24 = get("/bajas?idAdministrativo=ADMVO-1").body();
            String ficha = get("/pacientes/ficha?idAdministrativo=ADMVO-1&idPaciente=PAC-2").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-2").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(baja.contains("Paciente PAC-2 dado de baja.")),
                    () -> assertFalse(listadoCu23.contains("<td>PAC-2</td>")),
                    () -> assertTrue(listadoCu23.contains("<td>PAC-1</td>")),
                    () -> assertFalse(listadoCu24.contains("<td>PAC-2</td>")),
                    () -> assertTrue(ficha.contains("Ejemplo Dos")),
                    () -> assertTrue(auditoria.contains("<td>ADMVO-1</td><td>CU24</td><td>MODIFICAR</td><td>FICHA_PACIENTE</td>")));
        }

        @Test
        @DisplayName("un paciente recién dado de alta (CU23) no se puede solicitar sin médico a cargo (CU11) y un intento denegado se audita (CU35)")
        void pacienteNuevo() throws IOException, InterruptedException {
            // Ejecutar
            String alta = post("/pacientes/alta", "idAdministrativo=ADMVO-1&documento=12345678Z&nombre=Eva&apellidos=Ruiz"
                    + "&fechaNacimiento=2000-02-29").body();
            String id = alta.replaceAll("(?s).*Paciente (PAC-[0-9A-F]{8}) dado de alta.*", "$1");
            String solicitud = post("/solicitudes", "idMedico=MED-1&idPaciente=" + id + "&codigoTipoPrueba=MAMO"
                    + "&indicacionClinica=Cribado&justificacion=Control&prioridad=ORDINARIA").body();
            get("/pacientes/ficha?idAdministrativo=MED-1&idPaciente=" + id);
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=" + id).body();
            // Comprobar
            assertAll(
                    () -> assertTrue(solicitud.contains("no está a cargo de este médico")),
                    () -> assertTrue(auditoria.contains("<td>ADMVO-1</td><td>CU23</td><td>CREAR</td>")),
                    () -> assertTrue(auditoria.contains("<td>MED-1</td><td>CU23</td><td>CONSULTAR</td>")),
                    () -> assertTrue(auditoria.contains("DENEGADO")));
        }

        @Test
        @DisplayName("una solicitud creada por el médico (CU11) y un intento denegado quedan en la auditoría (CU35)")
        void accesosClinicosAuditados() throws IOException, InterruptedException {
            // Preparar: PAC-2 tiene un acceso de ejemplo y el aviso de su informe firmado (CU06); PAC-2 no está a
            // cargo de MED-2
            String auditoria = "/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-2";
            String antes = get(auditoria).body();
            // Ejecutar
            post("/solicitudes", "idMedico=MED-2&idPaciente=PAC-2&codigoTipoPrueba=MAMO"
                    + "&indicacionClinica=Cribado&justificacion=Control&prioridad=ORDINARIA");
            post("/solicitudes", "idMedico=MED-1&idPaciente=PAC-2&codigoTipoPrueba=MAMO"
                    + "&indicacionClinica=Cribado&justificacion=Control&prioridad=ORDINARIA");
            String despues = get(auditoria).body();
            // Comprobar
            assertAll(
                    () -> assertTrue(antes.contains("2 accesos, de ellos 0 denegados.")),
                    () -> assertTrue(despues.contains("4 accesos, de ellos 1 denegados.")),
                    () -> assertTrue(despues.contains("<td>MED-1</td><td>CU11</td><td>CREAR</td>")));
        }

        @Test
        @DisplayName("abrir una cita y registrar su realización (CU20) quedan en la auditoría del paciente (CU35)")
        void realizacionAuditada() throws IOException, InterruptedException {
            // Preparar: CITA-EJ-5 es el TAC de PAC-3, que solo tiene los avisos de sus informes de ejemplo (CU06)
            String auditoria = "/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-3";
            String antes = get(auditoria).body();
            // Ejecutar
            get("/realizacion?idMedico=MED-2&idCita=CITA-EJ-5");
            post("/realizacion/registrar", "idMedico=MED-2&idCita=CITA-EJ-5&fechaHora=2026-11-15T10%3A30"
                    + "&observaciones=Sin+incidencias&preparacion=on&consentimiento=on");
            String despues = get(auditoria).body();
            // Comprobar
            assertAll(
                    () -> assertFalse(antes.contains("CU20")),
                    () -> assertTrue(despues.contains("<td>MED-2</td><td>CU20</td><td>CONSULTAR</td>")),
                    () -> assertTrue(despues.contains("<td>MED-2</td><td>CU20</td><td>MODIFICAR</td>")));
        }

        @Test
        @DisplayName("una prueba que realiza el médico (CU20) se informa en el CU18: su solicitud pasa a INFORMADA (CU14) y queda auditado (CU35)")
        void realizacionInformadaYAuditada() throws IOException, InterruptedException {
            // Preparar: CITA-EJ-4 es la radiografía de PAC-1 (a cargo de MED-1), de la solicitud SOL-EJ-5
            String prueba = "idMedico=MED-1&idCita=CITA-EJ-4";
            String antesDeRealizar = get("/informes?" + prueba).body();
            post("/realizacion/registrar", prueba + "&fechaHora=2026-11-15T09%3A20");
            // Ejecutar
            post("/informes/guardar", prueba + "&hallazgos=Sin+condensaciones&conclusion=Normal"
                    + "&recomendaciones=Ninguna&accion=firmar");
            HttpResponse<String> firmado = post("/informes/firmar", prueba);
            String solicitudes = get("/mis-solicitudes?idMedico=MED-1").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(antesDeRealizar.contains("Solo se puede informar una prueba realizada")),
                    () -> assertTrue(firmado.body().contains("Informe firmado (versión 1)")),
                    () -> assertTrue(filaDe("SOL-EJ-5", solicitudes).contains("INFORMADA")),
                    () -> assertTrue(auditoria.contains("<td>MED-1</td><td>CU18</td><td>CREAR</td>")),
                    () -> assertTrue(auditoria.contains("<td>MED-1</td><td>CU18</td><td>MODIFICAR</td>")));
        }

        @Test
        @DisplayName("el informe firmado en el CU18 se consulta en el CU19 con sus imágenes, marcando al paciente de baja (CU24), y queda auditado (CU35)")
        void informeConsultadoConImagenes() throws IOException, InterruptedException {
            // Preparar: CITA-EJ-7 es la mamografía de PAC-2 (a cargo de MED-2) con el informe firmado en el CU18
            post("/bajas/confirmar", "idAdministrativo=ADMVO-1&idPaciente=PAC-2&motivo=Traslado");
            // Ejecutar
            String busqueda = get("/consulta-informes?idMedico=MED-2&idPaciente=PAC-2").body();
            String informe = get("/consulta-informes/informe?idMedico=MED-2&idCita=CITA-EJ-7").body();
            String imagenes = get("/consulta-informes/imagenes?idMedico=MED-2&idCita=CITA-EJ-7").body();
            String ajena = get("/consulta-informes/informe?idMedico=MED-1&idCita=CITA-EJ-7").body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-2").body();
            // Comprobar
            assertAll(
                    () -> assertTrue(busqueda.contains("PAC-2 (de baja)")),
                    () -> assertTrue(informe.contains("Informe de la prueba CITA-EJ-7")),
                    () -> assertTrue(imagenes.contains("Estudio 1.2.826.0.1.3680043.10.1019.3")),
                    () -> assertTrue(ajena.contains("Sin permisos")),
                    () -> assertTrue(auditoria.contains("<td>MED-2</td><td>CU19</td><td>CONSULTAR</td><td>ESTUDIO_IMAGEN</td>")),
                    () -> assertTrue(auditoria.contains("<td>MED-1</td><td>CU19</td><td>CONSULTAR</td><td>CITA</td>")));
        }

        @Test
        @DisplayName("CU21 registra una incidencia, redirige a la prueba y queda auditada (D-35)")
        void incidenciaRegistradaYAuditada() throws IOException, InterruptedException {
            // Ejecutar
            HttpResponse<String> registro = post("/incidencias/registrar", "idMedico=MED-1&idCita=CITA-EJ-21A"
                    + "&tipo=CLINICA&gravedad=GRAVE&descripcion=Reacci%C3%B3n+al+contraste&claveEnvio=ENVIO-APP");
            String prueba = get(registro.headers().firstValue("Location").orElseThrow()).body();
            String auditoria = get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-2").body();
            // Comprobar
            assertAll(
                    () -> assertEquals(303, registro.statusCode()),
                    () -> assertTrue(prueba.contains("Incidencia registrada correctamente")),
                    () -> assertTrue(prueba.contains("Reacción al contraste")),
                    () -> assertTrue(auditoria.contains("<td>MED-1</td><td>CU21</td><td>CREAR</td>")),
                    () -> assertTrue(auditoria.contains("<td>MED-1</td><td>CU21</td><td>CONSULTAR</td>")));
        }

        /** Fila de la tabla de solicitudes del CU14 que empieza por el identificador indicado. */
        private String filaDe(String idSolicitud, String html) {
            int inicio = html.indexOf("<td>" + idSolicitud + "</td>");
            return html.substring(inicio, html.indexOf("</tr>", inicio));
        }
    }

    @Test
    @DisplayName("main arranca en el puerto indicado y detener lo para")
    void mainArrancaYSePara() {
        assertAll(
                () -> AplicacionClienteWeb.main(new String[] {"0"}),
                AplicacionClienteWeb::detener,
                // Una segunda llamada sin servidor en marcha no hace nada
                AplicacionClienteWeb::detener);
    }
}
