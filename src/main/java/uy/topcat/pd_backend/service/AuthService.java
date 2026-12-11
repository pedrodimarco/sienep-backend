package uy.topcat.pd_backend.service;

import io.jsonwebtoken.ExpiredJwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.annotation.Transactional;
import java.util.Date;
import java.util.Optional;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.LoginResponseDto;
import uy.topcat.pd_backend.dto.LoginRequestDto;
import uy.topcat.pd_backend.dto.ChangePasswordRequestDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.model.Usuario;
import uy.topcat.pd_backend.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import uy.topcat.pd_backend.security.JwtService;
import uy.topcat.pd_backend.security.TokenBlacklistService;
import uy.topcat.pd_backend.security.UsuarioPrincipal;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final AuditoriaService auditoriaService;

    public LoginResponseDto login(LoginRequestDto request){
        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(request.getEmail());

        if (usuarioOpt.isEmpty()){
            auditoriaService.registrarLoginFallido(request.getEmail());
            throw new BadCredentialsException("Credenciales inválidas.");
        }

        Usuario usuario = usuarioOpt.get();

        if (!Boolean.TRUE.equals(usuario.getActivo())){
            auditoriaService.registrarLoginFallido(request.getEmail());
            throw new BadCredentialsException("Credenciales inválidas.");
        }

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
            auditoriaService.registrarLoginFallido(request.getEmail());
            throw new BadCredentialsException("Credenciales inválidas.");
        }

        UsuarioPrincipal principal = UsuarioPrincipal.fromUsuario(usuario);
        if (!principal.isEnabled()) {
            auditoriaService.registrarLoginFallido(request.getEmail());
            throw new BadCredentialsException("Credenciales inválidas.");
        }

        String token = jwtService.generateToken(principal);

        // La identidad proviene de las credenciales verificadas, no de una sesión previa.
        // Si la escritura de auditoría falla, el token no se entrega al cliente.
        auditoriaService.registrarLoginExitoso(usuario.getId(), usuario.getEmail());

        return new LoginResponseDto(token, usuario.getNombre());
    }

    @Transactional
    @Auditable(operacion = Operacion.MODIFICACION, entidad = "Usuario", incluirDetalle = false)
    public void cambiarPassword(Long idUsuario, ChangePasswordRequestDto request) {
        usuarioRepository.bloquearPorId(idUsuario);
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado."));

        if (!UsuarioPrincipal.fromUsuario(usuario).isEnabled()) {
            throw new BusinessException("El usuario está inactivo.");
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), usuario.getPassword())) {
            throw new BusinessException("La contraseña actual es incorrecta.");
        }

        if (request.getCurrentPassword().equals(request.getNewPassword())) {
            throw new BusinessException("La nueva contraseña debe ser distinta de la actual.");
        }

        usuario.cambiarPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        usuarioRepository.save(usuario);
    }

    @Transactional
    @Auditable(operacion = Operacion.LOGOUT, entidad = "Usuario", incluirDetalle = false)
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            throw new BadCredentialsException("Credenciales inválidas.");
        }

        String jti;
        Date expiracion;

        try {
            jti = jwtService.extractJti(token);
            expiracion = jwtService.extractExpiration(token);
        } catch (ExpiredJwtException e) {
            return;
        } catch (Exception e) {
            throw new BadCredentialsException("Credenciales inválidas.");
        }

        if (jti == null || jti.isBlank() || expiracion == null) {
            throw new BadCredentialsException("Credenciales inválidas.");
        }

        tokenBlacklistService.revocar(jti, expiracion.toInstant());
    }
}
