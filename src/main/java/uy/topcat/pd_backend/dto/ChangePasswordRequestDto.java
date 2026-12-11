package uy.topcat.pd_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Cambio de contraseña del usuario autenticado")
public class ChangePasswordRequestDto {

    @NotBlank(message = "La contraseña actual es obligatoria.")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "Contraseña actual. El ejemplo es ficticio.", example = "Ejemplo123",
        format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String currentPassword;

    @NotBlank(message = "La nueva contraseña es obligatoria.")
    @Size(min = 8, max = 20, message = "La nueva contraseña debe tener entre 8 y 20 caracteres.")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "Nueva contraseña, distinta de la actual. El ejemplo es ficticio.",
        example = "EjemploNuevo456", minLength = 8, maxLength = 20,
        format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String newPassword;
}
