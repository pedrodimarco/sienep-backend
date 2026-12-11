package uy.topcat.pd_backend.security;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import uy.topcat.pd_backend.model.Rol;
import uy.topcat.pd_backend.model.Usuario;
import uy.topcat.pd_backend.repository.UsuarioRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailServiceTest {
    @Mock UsuarioRepository usuarios;
    @InjectMocks UsuarioDetailService service;

    @ParameterizedTest
    @ValueSource(strings = {"sinRol", "rolInactivo", "usuarioInactivo"})
    void noCargaCuentaQueNoPuedeAutenticarse(String caso) {
        Usuario usuario = new Usuario();
        usuario.setActivo(!caso.equals("usuarioInactivo"));
        if (!caso.equals("sinRol")) {
            Rol rol = new Rol();
            rol.setNombre("ADMIN");
            rol.setActivo(!caso.equals("rolInactivo"));
            usuario.setRol(rol);
        }
        when(usuarios.findByEmailAndActivoTrue("ana@example.com")).thenReturn(Optional.of(usuario));
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("ana@example.com"));
    }

    @Test
    void invitadoActivo_siSeCargaSinHerenciaDeOtrosRoles() {
        Rol rol = new Rol();
        rol.setNombre("INVITADO");
        rol.setActivo(true);
        Usuario usuario = new Usuario();
        usuario.setActivo(true);
        usuario.setRol(rol);
        when(usuarios.findByEmailAndActivoTrue("ana@example.com")).thenReturn(Optional.of(usuario));
        var principal = service.loadUserByUsername("ana@example.com");
        assertTrue(principal.isEnabled());
        assertEquals("ROLE_INVITADO", principal.getAuthorities().iterator().next().getAuthority());
    }
}
