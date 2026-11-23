package es.uclm.esi.iso2.servidor.administrador.auditoria;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.IAccesoClinicoRepository;

/** Lógica del CU35: comprueba que es administrador, valida los filtros y devuelve las trazas del paciente. */
public class AuditoriaAccesosServiceImpl implements IAuditoriaAccesosService {

    private static final Comparator<AccesoClinico> MAS_RECIENTE_PRIMERO =
            Comparator.comparing(AccesoClinico::fechaHora).reversed();

    private final IControlAccesoAdministrador controlAcceso;
    private final IAccesoClinicoRepository registro;

    public AuditoriaAccesosServiceImpl(IControlAccesoAdministrador controlAcceso, IAccesoClinicoRepository registro) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.registro = Objects.requireNonNull(registro);
    }

    @Override
    public ResultadoAuditoria consultarAccesos(String idAdministrador, DatosConsultaAuditoria datos) {
        // 1. Identidad y permisos: solo el administrador del sistema ve las trazas
        if (idAdministrador == null || idAdministrador.isBlank() || !controlAcceso.esAdministrador(idAdministrador)) {
            throw new SecurityException("Solo un administrador del sistema puede consultar la auditoría de accesos.");
        }
        // 2. Datos obligatorios y coherentes
        if (datos == null || datos.idPaciente() == null || datos.idPaciente().isBlank()) {
            throw new IllegalArgumentException("El campo 'paciente' es obligatorio.");
        }
        LocalDate desde = datos.desde();
        LocalDate hasta = datos.hasta();
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
        }
        // 3. Trazas del paciente dentro del rango, de la más reciente a la más antigua
        String idPaciente = datos.idPaciente().strip();
        List<AccesoClinico> accesos = registro.buscarPorPaciente(idPaciente).stream()
                .filter(a -> desde == null || !a.fechaHora().toLocalDate().isBefore(desde))
                .filter(a -> hasta == null || !a.fechaHora().toLocalDate().isAfter(hasta))
                .sorted(MAS_RECIENTE_PRIMERO)
                .toList();
        return new ResultadoAuditoria(idPaciente, desde, hasta, accesos);
    }
}
