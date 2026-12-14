package es.uclm.esi.iso2.cliente.web.inicio;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import es.uclm.esi.iso2.cliente.web.administracion.agendas.AgendaDiariaHttp;
import es.uclm.esi.iso2.cliente.web.administracion.bajas.VistaBajasHtml;
import es.uclm.esi.iso2.cliente.web.administracion.cancelaciones.VistaCancelacionesHtml;
import es.uclm.esi.iso2.cliente.web.administracion.citas.CitasHttp;
import es.uclm.esi.iso2.cliente.web.administracion.huecos.VistaHuecosAgendaHtml;
import es.uclm.esi.iso2.cliente.web.administracion.incidencias.VistaIncidenciasAdmisionHtml;
import es.uclm.esi.iso2.cliente.web.administracion.informes.VistaInformesOperativosHtml;
import es.uclm.esi.iso2.cliente.web.administracion.listaespera.VistaListaEsperaHtml;
import es.uclm.esi.iso2.cliente.web.administracion.pacientes.VistaPacientesHtml;
import es.uclm.esi.iso2.cliente.web.administracion.seguimiento.VistaSeguimientoCitasHtml;
import es.uclm.esi.iso2.cliente.web.administrador.actividad.VistaActividadHtml;
import es.uclm.esi.iso2.cliente.web.administrador.auditoria.VistaAuditoriaHtml;
import es.uclm.esi.iso2.cliente.web.administrador.configuracion.VistaConfiguracionHtml;
import es.uclm.esi.iso2.cliente.web.administrador.estadisticas.VistaEstadisticasGlobalesHtml;
import es.uclm.esi.iso2.cliente.web.administrador.integraciones.VistaIntegracionesHtml;
import es.uclm.esi.iso2.cliente.web.administrador.reportes.VistaReportesUsoHtml;
import es.uclm.esi.iso2.cliente.web.administrador.roles.RolesHttp;
import es.uclm.esi.iso2.cliente.web.medico.agendas.AgendasHttp;
import es.uclm.esi.iso2.cliente.web.medico.agendas.ConsultaAgendasHttp;
import es.uclm.esi.iso2.cliente.web.medico.consultainformes.VistaConsultaInformesHtml;
import es.uclm.esi.iso2.cliente.web.medico.estadisticas.VistaEstadisticasSolicitudesHtml;
import es.uclm.esi.iso2.cliente.web.medico.incidencias.VistaIncidenciasHtml;
import es.uclm.esi.iso2.cliente.web.medico.informes.VistaInformesHtml;
import es.uclm.esi.iso2.cliente.web.medico.realizacion.VistaRealizacionHtml;
import es.uclm.esi.iso2.cliente.web.medico.seguimiento.VistaSeguimientoHtml;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.ConsultaSolicitudesHttp;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.SolicitudesHttp;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.VistaGestionSolicitudesHtml;
import es.uclm.esi.iso2.cliente.web.paciente.notificaciones.VistaNotificacionesHtml;
import es.uclm.esi.iso2.cliente.web.paciente.cancelaciones.VistaCancelacionesPacienteHtml;
import es.uclm.esi.iso2.cliente.web.paciente.citas.VistaCitasPacienteHtml;
import es.uclm.esi.iso2.cliente.web.paciente.encuestas.VistaEncuestasHtml;
import es.uclm.esi.iso2.cliente.web.paciente.cambios.VistaCambiosCitasHtml;
import es.uclm.esi.iso2.cliente.web.paciente.confirmaciones.VistaConfirmacionCitasHtml;
import es.uclm.esi.iso2.cliente.web.paciente.historial.VistaHistorialPruebasHtml;
import es.uclm.esi.iso2.cliente.web.paciente.informes.VistaAvisosInformesHtml;
import es.uclm.esi.iso2.cliente.web.paciente.incidencias.VistaIncidenciasPacienteHtml;
import es.uclm.esi.iso2.cliente.web.paciente.seguimiento.VistaPlanSeguimientoHtml;
import es.uclm.esi.iso2.servidor.FabricaGestionRoles;
import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.medico.agendas.FabricaGestionAgendas;
import es.uclm.esi.iso2.servidor.medico.incidencias.FabricaRegistroIncidencias;
import es.uclm.esi.iso2.servidor.medico.informes.FabricaCreacionInformes;
import es.uclm.esi.iso2.servidor.medico.realizacion.FabricaRegistroRealizacion;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/**
 * Página de inicio del cliente web (D-17): un menú por actor con los casos de uso que ya tienen pantalla
 * y los usuarios de ejemplo de cada uno. Cada caso de uso nuevo añade aquí su enlace.
 */
public final class VistaInicioHtml {

    private VistaInicioHtml() {
    }

    public static String inicio() {
        String medico = FabricaGestionAgendas.MEDICO_EJEMPLO;
        String administrativo = FabricaGestionCitasAdmin.ADMINISTRATIVO_EJEMPLO;
        String administrador = FabricaGestionRoles.ADMINISTRADOR_EJEMPLO;
        return cabecera("Radiodiagnóstico SESCAM")
                + "<p>Cliente web con comunicación simulada con el servidor (D-13). El usuario se indica en cada "
                + "formulario mientras no exista el inicio de sesión (SSO simulado).</p>\n"
                + seccion("Paciente (" + FabricaHistorialPruebas.PACIENTE_EJEMPLO + ")",
                        enlace(VistaCitasPacienteHtml.enlaceCitas(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                "CU01 - Consultar mis citas")
                                + enlace(VistaConfirmacionCitasHtml.enlaceConfirmarCitas(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                "CU02 - Confirmar mis citas")
                                + enlace(VistaCambiosCitasHtml.enlaceCambiarCitas(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                "CU03 - Pedir el cambio de una de mis citas")
                                + enlace(VistaCancelacionesPacienteHtml.enlaceCancelarCitas(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                "CU04 - Cancelar una de mis citas")
                                + enlace(VistaNotificacionesHtml.enlaceBuzon(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                        "CU05 - Recibir recordatorios de mis citas e instrucciones de preparación")
                                + enlace(VistaAvisosInformesHtml.enlaceAvisos(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                        "CU06 - Ver los avisos de mis informes disponibles")
                                + enlace(VistaHistorialPruebasHtml.enlaceHistorial(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                        "CU07 - Consultar mi historial de pruebas realizadas")
                                + enlace(VistaIncidenciasPacienteHtml.enlaceIncidencias(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                        "CU08 - Comunicar una incidencia")
                                + enlace(VistaEncuestasHtml.enlaceEncuestas(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                        "CU09 - Valorar mis pruebas realizadas")
                                + enlace(VistaPlanSeguimientoHtml.enlacePlan(FabricaHistorialPruebas.PACIENTE_EJEMPLO),
                                        "CU10 - Consultar mis pruebas de seguimiento y revisiones periódicas"))
                + seccion("Médico (" + medico + ", " + FabricaGestionAgendas.OTRO_MEDICO_EJEMPLO + ")",
                        enlace(SolicitudesHttp.RUTA_SOLICITUDES, "CU11 - Solicitar una prueba diagnóstica")
                                + enlace(VistaSeguimientoHtml.enlaceSeguimiento(medico, "PAC-1"),
                                        "CU12 - Prescribir pruebas de seguimiento")
                                + enlace(VistaGestionSolicitudesHtml.enlaceMisSolicitudes(medico),
                                        "CU14 - Gestionar mis solicitudes de pruebas")
                                + enlace(ConsultaSolicitudesHttp.RUTA_CONSULTA_SOLICITUDES + "?idMedico=" + url(medico),
                                        "CU15 - Consultar mis solicitudes de pruebas")
                                + enlace(AgendasHttp.RUTA_AGENDAS + "?idMedico=" + url(medico) + "&amp;idAgenda=AG-RX-1",
                                        "CU16 - Gestionar la disponibilidad de una agenda")
                                + enlace(ConsultaAgendasHttp.RUTA_CONSULTA_AGENDAS + "?idMedico=" + url(medico),
                                        "CU17 - Consultar las agendas de realización disponibles")
                                + enlace(VistaInformesHtml.enlacePrueba(medico, FabricaCreacionInformes.PRUEBA_SIN_INFORME),
                                        "CU18 - Crear el informe de una prueba realizada")
                                + enlace(VistaConsultaInformesHtml.enlaceBusqueda(medico),
                                        "CU19 - Consultar informes e imágenes de mis pacientes")
                                + enlace(VistaRealizacionHtml.enlaceCita(medico, FabricaRegistroRealizacion.CITA_SIN_REQUISITOS),
                                        "CU20 - Registrar la realización de una prueba")
                                + enlace(VistaIncidenciasHtml.enlacePrueba(medico, FabricaRegistroIncidencias.CITA_PASADA),
                                        "CU21 - Registrar incidencias de una prueba")
                                + enlace(VistaEstadisticasSolicitudesHtml.enlaceEstadisticas(medico),
                                        "CU22 - Consultar las estadísticas de mis solicitudes"))
                + seccion("Administrativo (" + administrativo + ")",
                        enlace(VistaPacientesHtml.enlacePacientes(administrativo),
                                "CU23 - Dar de alta y modificar datos de los pacientes")
                                + enlace(VistaBajasHtml.enlaceBajas(administrativo), "CU24 - Dar de baja a un paciente")
                                + enlace(CitasHttp.RUTA_CITAS + "?idAdministrativo=" + url(administrativo),
                                        "CU25 - Programar, reprogramar y consultar citas")
                                + enlace(VistaCancelacionesHtml.enlaceCancelaciones(administrativo, "PAC-2"),
                                        "CU26 - Cancelar una cita")
                                + enlace(AgendaDiariaHttp.RUTA_AGENDA_DIARIA + "?idAdministrativo=" + url(administrativo),
                                        "CU27 - Gestionar la agenda diaria de los médicos")
                                + enlace(VistaListaEsperaHtml.enlaceListaEspera(administrativo),
                                        "CU28 - Gestionar la lista de espera de pruebas")
                                + enlace(VistaHuecosAgendaHtml.enlaceHuecos(administrativo),
                                        "CU30 - Gestionar huecos disponibles en la agenda")
                                + enlace(VistaInformesOperativosHtml.enlaceInformes(administrativo),
                                        "CU31 - Informes operativos de ocupación, esperas y cancelaciones")
                                + enlace(VistaSeguimientoCitasHtml.enlaceSeguimientoCitas(administrativo),
                                        "CU13 - Citas de seguimiento pendientes de asignar")
                                + enlace(VistaIncidenciasAdmisionHtml.enlaceBandeja(administrativo),
                                        "CU08 - Incidencias comunicadas por los pacientes"))
                + seccion("Administrador (" + administrador + ")",
                        enlace(VistaConfiguracionHtml.enlaceConfiguracion(administrador),
                                "CU32 - Configurar los parámetros del sistema")
                                + enlace(RolesHttp.RUTA_ROLES + "?idAdministrador=" + url(administrador),
                                        "CU33 - Gestionar roles y permisos")
                                + enlace(VistaActividadHtml.enlaceActividad(administrador),
                                        "CU34 - Auditar las actividades del sistema")
                                + enlace(VistaAuditoriaHtml.enlaceAuditoria(administrador, "PAC-1"),
                                        "CU35 - Auditar los accesos a los datos clínicos de un paciente")
                                + enlace(VistaIntegracionesHtml.enlaceIntegraciones(administrador),
                                        "CU36 - Gestionar la integración con los sistemas hospitalarios")
                                + enlace(VistaEstadisticasGlobalesHtml.enlaceEstadisticas(administrador),
                                        "CU37 - Consultar estadísticas globales del servicio")
                                + enlace(VistaReportesUsoHtml.enlaceReportes(administrador),
                                        "CU38 - Reportes de uso del sistema"))
                + pie();
    }

    /** Página para una ruta que no existe. */
    public static String noEncontrada(String ruta) {
        return cabecera("Página no encontrada")
                + "<p>No existe la página <code>" + escapar(ruta) + "</code>. Vuelva al inicio.</p>\n" + pie();
    }

    private static String seccion(String actor, String elementos) {
        return "<section>\n<h2>" + escapar(actor) + "</h2>\n<ul>\n" + elementos + "</ul>\n</section>\n";
    }

    private static String enlace(String href, String texto) {
        return "<li><a href=\"" + href + "\">" + texto + "</a></li>\n";
    }
}
