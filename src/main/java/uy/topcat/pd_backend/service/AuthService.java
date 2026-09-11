package uy.topcat.pd_backend.service;

import io.jsonwebtoken.ExpiredJwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.Date;
import java.util.Optional;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.LoginResponseDto;
import uy.topcat.pd_backend.dto.LoginRequestDto;
import uy.topcat.pd_backend.exception.BusinessException;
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

    @Auditable(operacion = Operacion.LOGIN, entidad = "Usuario", incluirDetalle = false)
    public LoginResponseDto login(LoginRequestDto request){
        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(request.getEmail());

        if (usuarioOpt.isEmpty()){
            throw new BusinessException("Credenciales inválidas.");
        }

        Usuario usuario = usuarioOpt.get();

        if (!usuario.getActivo()){
            throw new BusinessException("El usuario está inactivo.");
        }

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
            throw new BusinessException("Credenciales inválidas.");
        }

        UsuarioPrincipal principal = UsuarioPrincipal.fromUsuario(usuario);

        String token = jwtService.generateToken(principal);

        return new LoginResponseDto(token, usuario.getNombre());
    }

    @Auditable(operacion = Operacion.LOGOUT, entidad = "Usuario", incluirDetalle = false)
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessException("No se recibió el token de sesión.");
        }

        String jti;
        Date expiracion;

        try {
            jti = jwtService.extractJti(token);
            expiracion = jwtService.extractExpiration(token);
        } catch (ExpiredJwtException e) {
            return;
        } catch (Exception e) {
            throw new BusinessException("El token de sesión no es válido.");
        }

        if (jti == null || jti.isBlank()) {
            throw new BusinessException("El token de sesión no admite revocación.");
        }

        tokenBlacklistService.revocar(jti, expiracion.toInstant());
    }
}
