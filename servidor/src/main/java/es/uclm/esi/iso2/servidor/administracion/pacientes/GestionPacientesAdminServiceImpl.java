package es.uclm.esi.iso2.servidor.administracion.pacientes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;

/** Lógica de negocio del CU23: alta y modificación de fichas de paciente por personal administrativo. */
public class GestionPacientesAdminServiceImpl implements IGestionPacientesAdminService {

    private static final String LETRAS_DNI = "TRWAGMYFPDXBNJZSQVHLCKE";
    private static final Pattern CORREO_VALIDO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern TELEFONO_VALIDO = Pattern.compile("^[+0-9(). -]{7,20}$");

    private final IPacienteRepository repositorio;
    private final IControlAccesoAdministrativo controlAcceso;
    private final Clock clock;

    public GestionPacientesAdminServiceImpl(
            IPacienteRepository repositorio,
            IControlAccesoAdministrativo controlAcceso) {
        this(repositorio, controlAcceso, Clock.systemDefaultZone());
    }

    public GestionPacientesAdminServiceImpl(
            IPacienteRepository repositorio,
            IControlAccesoAdministrativo controlAcceso,
            Clock clock) {
        this.repositorio = Objects.requireNonNull(repositorio);
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public List<FichaPaciente> consultarPacientes(String idUsuarioAdmin) {
        validarPermisos(idUsuarioAdmin);
        return repositorio.buscarTodos();
    }

    @Override
    public Optional<FichaPaciente> consultarPaciente(String idUsuarioAdmin, String idPaciente) {
        validarPermisos(idUsuarioAdmin);
        validarIdPaciente(idPaciente);
        return repositorio.buscarPorId(idPaciente.strip());
    }

    @Override
    public FichaPaciente darAlta(String idUsuarioAdmin, DatosFichaPaciente datos) {
        validarPermisos(idUsuarioAdmin);
        CamposValidados campos = validarDatos(datos);
        if (repositorio.buscarPorDocumentoIdentidad(campos.documentoIdentidad()).isPresent()) {
            throw new IllegalStateException("Ya existe una ficha con ese documento de identidad");
        }
        String idPaciente = "PAC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        return repositorio.darAlta(campos.aFicha(idPaciente));
    }

    @Override
    public FichaPaciente modificar(String idUsuarioAdmin, String idPaciente, DatosFichaPaciente datos) {
        validarPermisos(idUsuarioAdmin);
        validarIdPaciente(idPaciente);
        FichaPaciente existente = repositorio.buscarPorId(idPaciente.strip())
                .orElseThrow(() -> new IllegalArgumentException("No existe la ficha del paciente"));
        CamposValidados campos = validarDatos(datos);
        Optional<FichaPaciente> otraFicha = repositorio.buscarPorDocumentoIdentidad(campos.documentoIdentidad());
        if (otraFicha.isPresent() && !otraFicha.get().idPaciente().equals(existente.idPaciente())) {
            throw new IllegalStateException("Ya existe otra ficha con ese documento de identidad");
        }
        return repositorio.actualizar(campos.aFicha(existente.idPaciente()));
    }

    private void validarPermisos(String idUsuarioAdmin) {
        if (idUsuarioAdmin == null || idUsuarioAdmin.isBlank()
                || !controlAcceso.esAdministrativo(idUsuarioAdmin.strip())) {
            throw new SecurityException("Acceso denegado: solo personal administrativo puede gestionar pacientes");
        }
    }

    private static void validarIdPaciente(String idPaciente) {
        if (idPaciente == null || idPaciente.isBlank()) {
            throw new IllegalArgumentException("El identificador del paciente es obligatorio");
        }
    }

    private CamposValidados validarDatos(DatosFichaPaciente datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos del paciente son obligatorios");
        }
        String documento = normalizarDocumento(datos.documentoIdentidad());
        if (!documentoValido(documento)) {
            throw new IllegalArgumentException("El documento debe ser un DNI o NIE válido");
        }
        String nombre = obligatorio(datos.nombre(), "El nombre");
        String apellidos = obligatorio(datos.apellidos(), "Los apellidos");
        if (datos.fechaNacimiento() == null) {
            throw new IllegalArgumentException("La fecha de nacimiento es obligatoria");
        }
        if (datos.fechaNacimiento().isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede estar en el futuro");
        }
        String telefono = opcional(datos.telefono());
        if (!telefono.isEmpty() && !TELEFONO_VALIDO.matcher(telefono).matches()) {
            throw new IllegalArgumentException("El teléfono no tiene un formato válido");
        }
        String correo = opcional(datos.correo());
        if (!correo.isEmpty() && !CORREO_VALIDO.matcher(correo).matches()) {
            throw new IllegalArgumentException("El correo no tiene un formato válido");
        }
        return new CamposValidados(documento, nombre, apellidos, datos.fechaNacimiento(), telefono, correo);
    }

    private static String obligatorio(String valor, String nombreCampo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(nombreCampo + " es obligatorio");
        }
        return valor.strip();
    }

    private static String opcional(String valor) {
        return valor == null ? "" : valor.strip();
    }

    private static String normalizarDocumento(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.strip().replace(" ", "").replace("-", "").toUpperCase(Locale.ROOT);
    }

    private static boolean documentoValido(String documento) {
        if (documento.matches("^\\d{8}[A-Z]$")) {
            return documento.charAt(8) == LETRAS_DNI.charAt(Integer.parseInt(documento.substring(0, 8)) % 23);
        }
        if (documento.matches("^[XYZ]\\d{7}[A-Z]$")) {
            char primerCaracter = documento.charAt(0);
            int prefijo = primerCaracter == 'X' ? 0 : primerCaracter == 'Y' ? 1 : 2;
            int numero = Integer.parseInt(prefijo + documento.substring(1, 8));
            return documento.charAt(8) == LETRAS_DNI.charAt(numero % 23);
        }
        return false;
    }

    private record CamposValidados(
            String documentoIdentidad,
            String nombre,
            String apellidos,
            LocalDate fechaNacimiento,
            String telefono,
            String correo) {

        private FichaPaciente aFicha(String idPaciente) {
            return new FichaPaciente(idPaciente, documentoIdentidad, nombre, apellidos, fechaNacimiento, telefono, correo);
        }
    }
}
