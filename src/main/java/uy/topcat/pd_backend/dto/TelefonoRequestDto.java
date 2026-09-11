package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para registrar un teléfono")
public class TelefonoRequestDto {

  @Schema(description = "Número de teléfono (máx. 30 caracteres)", example = "+598 99 123 456")
  @NotBlank(message = "El número es obligatorio.")
  @Size(max = 30, message = "El número puede contener hasta 30 caracteres.")
  private String numero;

  @Schema(description = "ID del estudiante asociado", example = "1")
  @NotNull(message = "El estudiante es obligatorio.")
  private Long idEstudiante;
}
