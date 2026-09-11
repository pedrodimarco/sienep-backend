package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Solicitud de inicio de sesión")
public class LoginRequestDto {
    @Schema(description = "Email del usuario", example = "usuario@correo.com")
    @NotBlank(message = "El email es obligatorio.")
    @Email(message = "El email debe tener un formato válido.")
    private String email;

    @Schema(description = "Contraseña del usuario", example = "miPassword123")
    @NotBlank(message = "La contraseña es obligatoria.")
    private String password;
}
