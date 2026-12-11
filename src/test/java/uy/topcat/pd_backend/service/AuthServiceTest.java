package uy.topcat.pd_backend.service;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.BadCredentialsException;
import uy.topcat.pd_backend.dto.LoginRequestDto;
import uy.topcat.pd_backend.dto.LoginResponseDto;
import uy.topcat.pd_backend.dto.ChangePasswordRequestDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.model.Usuario;
import uy.topcat.pd_backend.model.Rol;
import uy.topcat.pd_backend.repository.UsuarioRepository;
import uy.topcat.pd_backend.security.JwtService;
import uy.topcat.pd_backend.security.TokenBlacklistService;
import uy.topcat.pd_backend.security.UsuarioPrincipal;

import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private AuthService authService;

    private LoginRequestDto request(String email, String password) {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setEmail(email);
        dto.setPassword(password);
        return dto;
    }

    private Usuario usuarioActivo() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("ana@example.com");
        usuario.setNombre("Ana");
        usuario.setPassword("hashed");
        usuario.setActivo(true);
        Rol rol = new Rol();
        rol.setNombre("ESTUDIANTE");
        rol.setActivo(true);
        usuario.setRol(rol);
        return usuario;
    }

    @Test
    void login_usuarioInexistente_lanzaBadCredentialsException() {
        when(usuarioRepository.findByEmail("ana@example.com")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class,
                () -> authService.login(request("ana@example.com", "secret")));
        verify(jwtService, never()).generateToken(any());
        verify(auditoriaService).registrarLoginFallido("ana@example.com");
    }

    @Test
    void login_usuarioInactivo_lanzaBadCredentialsException() {
        Usuario usuario = usuarioActivo();
        usuario.setActivo(false);
        when(usuarioRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(usuario));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(request("ana@example.com", "secret")));
        verify(jwtService, never()).generateToken(any());
        verify(auditoriaService).registrarLoginFallido("ana@example.com");
    }

    @Test
    void login_passwordIncorrecto_lanzaBadCredentialsException() {
        Usuario usuario = usuarioActivo();
        when(usuarioRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("mala", "hashed")).thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> authService.login(request("ana@example.com", "mala")));
        verify(jwtService, never()).generateToken(any());
        verify(auditoriaService).registrarLoginFallido("ana@example.com");
    }

    @Test
    void login_ok_devuelveTokenYNombre() {
        Usuario usuario = usuarioActivo();
        when(usuarioRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);
        when(jwtService.generateToken(any(UsuarioPrincipal.class))).thenReturn("jwt-token");

        LoginResponseDto response = authService.login(request("ana@example.com", "secret"));

        assertEquals("jwt-token", response.getToken());
        assertEquals("Ana", response.getNombre());
        verify(auditoriaService).registrarLoginExitoso(1L, "ana@example.com");
        verify(auditoriaService, never()).registrarLoginFallido(any());
    }

    @Test
    void login_rolInactivo_rechazaYAuditaComoAnonimoSinEmitirToken() {
        Usuario usuario = usuarioActivo();
        usuario.getRol().setNombre("ADMIN");
        usuario.getRol().setActivo(false);
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);

        assertThrows(BadCredentialsException.class, () -> authService.login(request(usuario.getEmail(), "secret")));
        verifyNoInteractions(jwtService);
        verify(auditoriaService).registrarLoginFallido(usuario.getEmail());
        verifyNoMoreInteractions(auditoriaService);
    }

    @Test
    void login_sinRol_rechazaSinConvertirLaCuentaEnEstudiante() {
        Usuario usuario = usuarioActivo();
        usuario.setRol(null);
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);

        assertThrows(BadCredentialsException.class, () -> authService.login(request(usuario.getEmail(), "secret")));
        verifyNoInteractions(jwtService);
        verify(auditoriaService).registrarLoginFallido(usuario.getEmail());
    }

    @Test
    void login_fallaAuditoria_noEntregaTokenNiRegistraFalloDeCredenciales() {
        Usuario usuario = usuarioActivo();
        when(usuarioRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);
        when(jwtService.generateToken(any())).thenReturn("token-no-entregado");
        doThrow(new IllegalStateException("Auditoría no disponible"))
                .when(auditoriaService).registrarLoginExitoso(1L, "ana@example.com");

        assertThrows(IllegalStateException.class,
                () -> authService.login(request("ana@example.com", "secret")));
        verify(auditoriaService, never()).registrarLoginFallido(any());
    }

    @Test
    void login_fallaGeneracionDeToken_noRegistraUnLoginExitoso() {
        Usuario usuario = usuarioActivo();
        when(usuarioRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);
        when(jwtService.generateToken(any())).thenThrow(new IllegalStateException("Token no disponible"));

        assertThrows(IllegalStateException.class,
                () -> authService.login(request("ana@example.com", "secret")));
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void cambiarPassword_usuarioInexistente_noGuarda() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> authService.cambiarPassword(1L, new ChangePasswordRequestDto()));
        verify(usuarioRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void cambiarPassword_usuarioInactivo_noGuarda() {
        Usuario usuario = usuarioActivo();
        usuario.setActivo(false);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThrows(BusinessException.class,
                () -> authService.cambiarPassword(1L, new ChangePasswordRequestDto()));
        verify(usuarioRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void logout_tokenValido_revocaElJti() {
        Date expiracion = Date.from(Instant.now().plusSeconds(600));
        when(jwtService.extractJti("jwt-token")).thenReturn("jti-123");
        when(jwtService.extractExpiration("jwt-token")).thenReturn(expiracion);

        authService.logout("jwt-token");

        verify(tokenBlacklistService).revocar("jti-123", expiracion.toInstant());
    }

    @Test
    void logout_sinToken_lanzaBadCredentialsException() {
        assertThrows(BadCredentialsException.class, () -> authService.logout(null));
        verifyNoInteractions(tokenBlacklistService);
    }

    @Test
    void logout_tokenInvalido_lanzaBadCredentialsException() {
        when(jwtService.extractJti("basura")).thenThrow(new MalformedJwtException("mal formado"));

        assertThrows(BadCredentialsException.class, () -> authService.logout("basura"));
        verifyNoInteractions(tokenBlacklistService);
    }

    @Test
    void logout_tokenSinJti_lanzaBadCredentialsException() {
        when(jwtService.extractJti("jwt-viejo")).thenReturn(null);
        when(jwtService.extractExpiration("jwt-viejo"))
                .thenReturn(Date.from(Instant.now().plusSeconds(600)));

        assertThrows(BadCredentialsException.class, () -> authService.logout("jwt-viejo"));
        verifyNoInteractions(tokenBlacklistService);
    }

    @Test
    void logout_tokenExpirado_noHaceNada() {
        when(jwtService.extractJti("jwt-vencido"))
                .thenThrow(new ExpiredJwtException(null, null, "vencido"));

        assertDoesNotThrow(() -> authService.logout("jwt-vencido"));
        verifyNoInteractions(tokenBlacklistService);
    }
}
