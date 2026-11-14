package es.uclm.esi.iso2.servidor.cu33;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class Usuario {
    private final String idUsuario;
    private final String nombre;
    private Rol rol;
    private boolean activo;
    private final Set<String> permisos;

    public Usuario(String idUsuario, String nombre, Rol rol, boolean activo, Set<String> permisos) {
        this.idUsuario = idUsuario;
        this.nombre = nombre;
        this.rol = rol;
        this.activo = activo;
        this.permisos = permisos != null ? new HashSet<>(permisos) : new HashSet<>();
    }

    public String getIdUsuario() { return idUsuario; }
    public String getNombre() { return nombre; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public Set<String> getPermisos() { return Collections.unmodifiableSet(permisos); }
    public void agregarPermiso(String permiso) { permisos.add(permiso); }
    public void revocarPermiso(String permiso) { permisos.remove(permiso); }
}
