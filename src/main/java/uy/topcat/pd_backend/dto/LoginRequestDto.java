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
    @Schema(description = "Email del usuario. El ejemplo es ficticio.", example = "usuario@example.invalid")
    @NotBlank(message = "El email es obligatorio.")
    @Email(message = "El email debe tener un formato válido.")
    private String email;

    @Schema(description = "Contraseña del usuario. El ejemplo es ficticio.", example = "Ejemplo123",
        format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
    @NotBlank(message = "La contraseña es obligatoria.")
    private String password;
}
