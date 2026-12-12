package app.usuarios_service;

import java.util.Set;

public enum Rol {

    ALUMNO(Set.of(
            Permiso.VER_ANUNCIOS,
            Permiso.RESOLVER_CUESTIONARIOS,
            Permiso.VER_RESULTADOS_PROPIOS,
            Permiso.MODIFICAR_PERFIL
    )),

    PROFESOR(Set.of(
            Permiso.VER_ANUNCIOS,
            Permiso.GESTIONAR_ANUNCIOS,
            Permiso.GESTIONAR_CUESTIONARIOS,
            Permiso.VER_RESULTADOS_PROPIOS,
            Permiso.VER_RESULTADOS_ALUMNOS,
            Permiso.GESTIONAR_MATERIAS,
            Permiso.VER_ALUMNOS,
            Permiso.MODIFICAR_PERFIL
    )),

    COORDINADOR(Set.of(
            Permiso.VER_ANUNCIOS,
            Permiso.GESTIONAR_ANUNCIOS,
            Permiso.GESTIONAR_CUESTIONARIOS,
            Permiso.VER_RESULTADOS_PROPIOS,
            Permiso.VER_RESULTADOS_ALUMNOS,
            Permiso.GESTIONAR_MATERIAS,
            Permiso.GESTIONAR_PROFESORES,
            Permiso.VER_ALUMNOS,
            Permiso.VER_PROFESORES,
            Permiso.MODIFICAR_PERFIL
    )),

    ADMINISTRADOR(Set.of(Permiso.values()));

    private final Set<Permiso> permisos;

    Rol(Set<Permiso> permisos) {
        this.permisos = permisos;
    }

    public Set<Permiso> getPermisos() {
        return permisos;
    }

    public boolean tienePermiso(Permiso permiso) {
        return permisos.contains(permiso);
    }
}