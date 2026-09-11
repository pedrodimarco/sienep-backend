package uy.topcat.pd_backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import uy.topcat.pd_backend.model.Estudiante;
import uy.topcat.pd_backend.model.Rol;
import uy.topcat.pd_backend.model.Usuario;

class UsuarioPrincipalTest {

    private Rol rol(String nombre) {
        Rol rol = new Rol();
        rol.setNombre(nombre);
        return rol;
    }

    private Usuario usuario(Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setEmail("ana@example.com");
        usuario.setActivo(true);
        usuario.setRol(rol);
        return usuario;
    }

    private Estudiante estudiante(Rol rol) {
        Estudiante estudiante = new Estudiante();
        estudiante.setEmail("esteban@example.com");
        estudiante.setActivo(true);
        estudiante.setRol(rol);
        return estudiante;
    }

    @Test
    void adminSinFichaDeEstudiante_conservaSuRol() {
        UsuarioPrincipal principal = UsuarioPrincipal.fromUsuario(usuario(rol("ADMIN")));

        assertEquals(List.of("ADMIN"), principal.getRoleNames());
    }

    @Test
    void funcionarioSinFichaDeEstudiante_conservaSuRol() {
        UsuarioPrincipal principal = UsuarioPrincipal.fromUsuario(usuario(rol("FUNCIONARIO")));

        assertEquals(List.of("FUNCIONARIO"), principal.getRoleNames());
    }

    @Test
    void estudianteConFicha_conservaSuRol() {
        UsuarioPrincipal principal = UsuarioPrincipal.fromUsuario(estudiante(rol("ESTUDIANTE")));

        assertEquals(List.of("ESTUDIANTE"), principal.getRoleNames());
    }

    @Test
    void unEstudiantePuedeSerFuncionario_elRolYaNoDependeDeSerEstudiante() {
        UsuarioPrincipal principal = UsuarioPrincipal.fromUsuario(estudiante(rol("FUNCIONARIO")));

        assertEquals(List.of("FUNCIONARIO"), principal.getRoleNames());
    }

    @Test
    void sinRol_caeEnEstudianteQueEsElMenosPrivilegiado() {
        assertEquals(List.of("ESTUDIANTE"), UsuarioPrincipal.fromUsuario(usuario(null)).getRoleNames());
        assertEquals(List.of("ESTUDIANTE"), UsuarioPrincipal.fromUsuario(usuario(rol(null))).getRoleNames());
        assertEquals(List.of("ESTUDIANTE"), UsuarioPrincipal.fromUsuario(usuario(rol("  "))).getRoleNames());
    }

    @Test
    void rolDesconocido_caeEnEstudiante() {
        assertEquals(List.of("ESTUDIANTE"),
                UsuarioPrincipal.fromUsuario(usuario(rol("SUPERUSUARIO"))).getRoleNames());
    }

    @Test
    void rolSeNormalizaAMayusculas() {
        assertEquals(List.of("ADMIN"), UsuarioPrincipal.fromUsuario(usuario(rol(" admin "))).getRoleNames());
    }

    @Test
    void authoritiesLlevanElPrefijoRole() {
        UsuarioPrincipal principal = UsuarioPrincipal.fromUsuario(usuario(rol("ADMIN")));

        assertEquals("ROLE_ADMIN", principal.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void usuarioInactivo_noEstaHabilitado() {
        Usuario usuario = usuario(rol("ADMIN"));
        usuario.setActivo(false);

        assertFalse(UsuarioPrincipal.fromUsuario(usuario).isEnabled());
        assertTrue(UsuarioPrincipal.fromUsuario(usuario(rol("ADMIN"))).isEnabled());
    }
}
