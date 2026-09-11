package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Respuesta de inicio de sesión con token JWT")
public class LoginResponseDto {
    @Schema(description = "Token JWT para autenticación", example = "eyJhbGciOiJIUzI1NiIs...")
    private String token;

    @Schema(description = "Nombre del usuario autenticado", example = "Pedro")
    private String nombre;
}
