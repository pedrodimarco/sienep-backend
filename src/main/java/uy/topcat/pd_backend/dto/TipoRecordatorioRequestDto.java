package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para crear o actualizar un tipo de recordatorio")
public class TipoRecordatorioRequestDto {

  @Schema(description = "Nombre del tipo de recordatorio (máx. 30 caracteres)", example = "SEGUIMIENTO")
  @NotBlank(message = "El nombre es obligatorio.")
  @Size(max = 30, message = "El nombre puede contener hasta 30 caracteres.")
  private String nombre;
}
