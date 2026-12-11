package uy.topcat.pd_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uy.topcat.pd_backend.dto.LoginRequestDto;
import uy.topcat.pd_backend.dto.LoginResponseDto;
import uy.topcat.pd_backend.dto.ChangePasswordRequestDto;
import uy.topcat.pd_backend.dto.CuentaPropiaResponseDto;
import uy.topcat.pd_backend.dto.ErrorResponse;
import uy.topcat.pd_backend.security.UsuarioPrincipal;
import uy.topcat.pd_backend.service.AuthService;

@RestController
@RequestMapping("/api/auth/v1")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Inicio/cierre de sesión y cambio de contraseña propio")
public class AuthController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthService authService;

    @Operation(summary = "Consultar mi cuenta",
        description = "Disponible para cualquier rol activo, incluido INVITADO. La identidad proviene del JWT.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cuenta autenticada"),
        @ApiResponse(responseCode = "401", description = "Autenticación inválida",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/me")
    public CuentaPropiaResponseDto miCuenta(@AuthenticationPrincipal UsuarioPrincipal principal) {
        var usuario = principal.getUsuario();
        return new CuentaPropiaResponseDto(usuario.getId(), usuario.getNombre(), usuario.getApellido(),
                usuario.getEmail(), principal.getRoleNames().getFirst());
    }

    @Operation(summary = "Iniciar sesión", description = "Autentica un usuario con email y contraseña, retornando un token JWT")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login exitoso",
            content = @Content(schema = @Schema(implementation = LoginResponseDto.class))),
        @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "401", description = "Credenciales inválidas; no distingue existencia o estado de la cuenta",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/login")
    public LoginResponseDto login(@Valid @RequestBody LoginRequestDto request){
        return authService.login(request);
    }

    @Operation(summary = "Cambiar contraseña propia",
        description = "Requiere un JWT válido y la contraseña actual. El usuario se obtiene del token, "
            + "sin recibir un ID ni un email. Disponible para cualquier cuenta activa.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Contraseña actualizada", content = @Content),
        @ApiResponse(responseCode = "400", description = "Contraseña actual incorrecta o nueva inválida"),
        @ApiResponse(responseCode = "401", description = "Autenticación ausente o inválida",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping("/password")
    public ResponseEntity<Void> cambiarPassword(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody ChangePasswordRequestDto request) {
        authService.cambiarPassword(principal.getUsuario().getId(), request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Cerrar sesión",
        description = "Revoca el token JWT enviado en el header Authorization: deja de autenticar "
            + "aunque no haya expirado todavía")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Sesión cerrada correctamente"),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader){
        authService.logout(extraerToken(authHeader));
        return ResponseEntity.ok("Sesión cerrada correctamente.");
    }

    private String extraerToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            return null;
        }
        return authHeader.substring(BEARER_PREFIX.length()).trim();
    }
}
