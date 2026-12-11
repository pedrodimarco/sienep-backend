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
    @Schema(description = "JWT para Authorize, sin agregar el prefijo Bearer. El ejemplo no es un token válido.",
        example = "JWT_DE_EJEMPLO_NO_VALIDO", accessMode = Schema.AccessMode.READ_ONLY)
    private String token;

    @Schema(description = "Nombre del usuario autenticado", example = "Persona", accessMode = Schema.AccessMode.READ_ONLY)
    private String nombre;
}
