package es.uclm.esi.iso2.servidor.administracion.pacientes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;

/**
 * Lógica del CU23: comprueba que es administrativo, valida los datos y guarda la ficha en el repositorio
 * compartido, de modo que el resto del sistema ve el cambio al momento (D-21).
 */
public class GestionPacientesServiceImpl implements IGestionPacientesService {

    static final int MAX_NOMBRE = 60;
    static final int MAX_APELLIDOS = 100;
    static final int MAX_CORREO = 254;

    /** Prefijo internacional opcional y de 9 a 15 cifras, ya sin espacios ni guiones. */
    private static final Pattern TELEFONO = Pattern.compile("\\+?[0-9]{9,15}");
    private static final Pattern CORREO = Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");

    private final IPacienteRepository pacientes;
    private final IControlAccesoAdministrativo controlAcceso;
    private final Clock reloj;

    public GestionPacientesServiceImpl(IPacienteRepository pacientes, IControlAccesoAdministrativo controlAcceso,
                                       Clock reloj) {
        this.pacientes = Objects.requireNonNull(pacientes);
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public ResultadoListadoPacientes consultarPacientes(String idAdministrativo, String filtro) {
        comprobarAdministrativo(idAdministrativo);
        List<FichaPaciente> encontrados = pacientes.buscarTodas().stream()
                .filter(ficha -> cumple(ficha, opcional(filtro)))
                .toList();
        return new ResultadoListadoPacientes(encontrados);
    }

    @Override
    public ResultadoPaciente consultarPaciente(String idAdministrativo, String idPaciente) {
        comprobarAdministrativo(idAdministrativo);
        return new ResultadoPaciente(buscar(idPaciente), null);
    }

    @Override
    public ResultadoPaciente darDeAlta(String idAdministrativo, DatosPaciente datos) {
        // 1. Permisos antes que los datos (CA3)
        comprobarAdministrativo(idAdministrativo);
        // 2. Datos completos y correctos (CA1)
        FichaPaciente ficha = validar(nuevoIdentificador(), datos);
        // 3. El repositorio comprueba que el documento no se repite y guarda, como una unidad
        pacientes.darDeAlta(ficha);
        return new ResultadoPaciente(ficha, "Paciente " + ficha.idPaciente() + " dado de alta.");
    }

    @Override
    public ResultadoPaciente modificar(String idAdministrativo, String idPaciente, DatosPaciente datos) {
        comprobarAdministrativo(idAdministrativo);
        FichaPaciente ficha = validar(buscar(idPaciente).idPaciente(), datos);
        pacientes.modificar(ficha);
        return new ResultadoPaciente(ficha, "Datos del paciente " + ficha.idPaciente() + " modificados.");
    }

    private void comprobarAdministrativo(String idAdministrativo) {
        if (idAdministrativo == null || idAdministrativo.isBlank()
                || !controlAcceso.esAdministrativo(idAdministrativo.strip())) {
            throw new SecurityException("Solo el personal administrativo puede gestionar los datos de los pacientes.");
        }
    }

    private FichaPaciente buscar(String idPaciente) {
        return pacientes.buscarPorId(obligatorio(idPaciente, "paciente"))
                .orElseThrow(() -> new IllegalArgumentException("No existe ningún paciente con ese identificador."));
    }

    private FichaPaciente validar(String idPaciente, DatosPaciente datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos del paciente.");
        }
        DocumentoIdentidad documento = new DocumentoIdentidad(datos.documento());
        String nombre = obligatorio(datos.nombre(), "nombre");
        comprobarLongitud(nombre, MAX_NOMBRE, "nombre");
        String apellidos = obligatorio(datos.apellidos(), "apellidos");
        comprobarLongitud(apellidos, MAX_APELLIDOS, "apellidos");
        if (datos.fechaNacimiento() == null) {
            throw new IllegalArgumentException("El campo 'fecha de nacimiento' es obligatorio y debe ser una fecha válida.");
        }
        if (datos.fechaNacimiento().isAfter(LocalDate.now(reloj))) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura.");
        }
        String telefono = opcional(datos.telefono()).replaceAll("[\\s-]", "");
        if (!telefono.isEmpty() && !TELEFONO.matcher(telefono).matches()) {
            throw new IllegalArgumentException("El teléfono debe tener de 9 a 15 cifras, con un + delante si lleva prefijo.");
        }
        String correo = opcional(datos.correo());
        comprobarLongitud(correo, MAX_CORREO, "correo electrónico");
        if (!correo.isEmpty() && !CORREO.matcher(correo).matches()) {
            throw new IllegalArgumentException("El correo electrónico no es válido.");
        }
        return new FichaPaciente(idPaciente, documento, nombre, apellidos, datos.fechaNacimiento(), telefono, correo);
    }

    /** Busca el texto en el identificador, el nombre y apellidos o el documento (escrito de cualquier forma). */
    private static boolean cumple(FichaPaciente ficha, String filtro) {
        String texto = filtro.toLowerCase(Locale.ROOT);
        String documento = DocumentoIdentidad.normalizar(filtro);
        return ficha.idPaciente().toLowerCase(Locale.ROOT).contains(texto)
                || (ficha.nombre() + " " + ficha.apellidos()).toLowerCase(Locale.ROOT).contains(texto)
                || (!documento.isEmpty() && ficha.documento().valor().contains(documento));
    }

    private static String nuevoIdentificador() {
        return "PAC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private static String obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El campo '" + campo + "' es obligatorio.");
        }
        return valor.strip();
    }

    private static String opcional(String valor) {
        return valor == null ? "" : valor.strip();
    }

    private static void comprobarLongitud(String valor, int maximo, String campo) {
        if (valor.length() > maximo) {
            throw new IllegalArgumentException("El campo '" + campo + "' admite como mucho " + maximo + " caracteres.");
        }
    }
}
