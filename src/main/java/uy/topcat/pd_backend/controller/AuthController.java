package uy.topcat.pd_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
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
        description = "Disponible para cualquier cuenta y rol activos, incluido INVITADO. La identidad proviene del JWT; "
            + "no recibe un ID de usuario ni devuelve credenciales.")
    @SecurityRequirement(name = "BearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cuenta autenticada",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CuentaPropiaResponseDto.class))),
        @ApiResponse(responseCode = "401", description = "Token ausente, inválido, vencido o revocado; cuenta o rol no habilitados",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(value = """
                    {"timestamp":"2026-01-01T12:00:00","status":401,"error":"Unauthorized",
                    "message":"Autenticación ausente o inválida.","path":"/api/auth/v1/me"}
                    """)))
    })
    @GetMapping("/me")
    public CuentaPropiaResponseDto miCuenta(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal) {
        var usuario = principal.getUsuario();
        return new CuentaPropiaResponseDto(usuario.getId(), usuario.getNombre(), usuario.getApellido(),
                usuario.getEmail(), principal.getRoleNames().getFirst());
    }

    @Operation(summary = "Iniciar sesión",
        description = "Público: no requiere un token previo. Verifica email y contraseña de una cuenta y rol activos. "
            + "Devuelve token y nombre; copiar el token en Authorize sin el prefijo Bearer. Los ejemplos son ficticios.")
    @SecurityRequirements
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login exitoso",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = LoginResponseDto.class))),
        @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(value = """
                    {"timestamp":"2026-01-01T12:00:00","status":400,"error":"Bad Request",
                    "message":"Error de validación en los datos enviados","path":"/api/auth/v1/login",
                    "fieldErrors":[{"field":"email","message":"El email debe tener un formato válido."}]}
                    """))),
        @ApiResponse(responseCode = "401", description = "Credenciales inválidas; no distingue existencia o estado de la cuenta",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(value = """
                    {"timestamp":"2026-01-01T12:00:00","status":401,"error":"Unauthorized",
                    "message":"Credenciales inválidas.","path":"/api/auth/v1/login"}
                    """))),
        @ApiResponse(responseCode = "500", description = "Error interno; si no se puede guardar la auditoría no se entrega el token",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(value = """
                    {"timestamp":"2026-01-01T12:00:00","status":500,"error":"Internal Server Error",
                    "message":"Ocurrió un error interno","path":"/api/auth/v1/login"}
                    """)))
    })
    @PostMapping("/login")
    public LoginResponseDto login(@Valid @RequestBody LoginRequestDto request){
        return authService.login(request);
    }

    @Operation(summary = "Cambiar contraseña propia",
        description = "Requiere un JWT válido y la contraseña actual. El usuario se obtiene del token, "
            + "sin recibir un ID ni un email. Disponible para cualquier cuenta y rol activos, incluido INVITADO. "
            + "La nueva contraseña debe tener entre 8 y 20 caracteres y ser distinta de la actual. "
            + "Al completar el cambio se invalidan todas las sesiones anteriores de esta cuenta, incluida la utilizada: "
            + "iniciar sesión nuevamente y reemplazar el token en Authorize. Cambio y auditoría se confirman juntos.")
    @SecurityRequirement(name = "BearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Contraseña actualizada", content = @Content),
        @ApiResponse(responseCode = "400", description = "Contraseña actual incorrecta, nueva inválida o igual a la actual",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(value = """
                    {"timestamp":"2026-01-01T12:00:00","status":400,"error":"Bad Request",
                    "message":"La contraseña actual es incorrecta.","path":"/api/auth/v1/password"}
                    """))),
        @ApiResponse(responseCode = "401", description = "Autenticación ausente o inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(value = """
                    {"timestamp":"2026-01-01T12:00:00","status":401,"error":"Unauthorized",
                    "message":"Autenticación ausente o inválida.","path":"/api/auth/v1/password"}
                    """))),
        @ApiResponse(responseCode = "500", description = "Error interno; un fallo de auditoría revierte el cambio",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(value = """
                    {"timestamp":"2026-01-01T12:00:00","status":500,"error":"Internal Server Error",
                    "message":"Ocurrió un error interno","path":"/api/auth/v1/password"}
                    """)))
    })
    @PutMapping("/password")
    public ResponseEntity<Void> cambiarPassword(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody ChangePasswordRequestDto request) {
        authService.cambiarPassword(principal.getUsuario().getId(), request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Cerrar sesión",
        description = "Enviar el token mediante Authorize. Revoca únicamente ese JWT en PostgreSQL hasta su vencimiento, "
            + "también después de reiniciar el backend; las demás sesiones siguen vigentes. "
            + "Es idempotente: un token firmado ya vencido o revocado también devuelve 200. "
            + "Revocación y auditoría se confirman juntas. Al finalizar, quitar el token de Authorize.")
    @SecurityRequirement(name = "BearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Sesión cerrada correctamente; cuerpo de texto",
            content = @Content(mediaType = "text/plain", schema = @Schema(type = "string"),
                examples = @ExampleObject(value = "Sesión cerrada correctamente."))),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(value = """
                    {"timestamp":"2026-01-01T12:00:00","status":401,"error":"Unauthorized",
                    "message":"Credenciales inválidas.","path":"/api/auth/v1/logout"}
                    """))),
        @ApiResponse(responseCode = "500", description = "Error interno; la revocación no se confirma si falla la auditoría",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(value = """
                    {"timestamp":"2026-01-01T12:00:00","status":500,"error":"Internal Server Error",
                    "message":"Ocurrió un error interno","path":"/api/auth/v1/logout"}
                    """)))
    })
    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader){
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
