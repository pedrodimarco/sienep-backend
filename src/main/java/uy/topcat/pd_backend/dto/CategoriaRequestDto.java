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
@Schema(description = "Datos para crear o actualizar una categoría")
public class CategoriaRequestDto {

  @Schema(description = "Nombre de la categoría (máx. 50 caracteres)", example = "Documentación")
  @NotBlank(message = "El nombre es obligatorio.")
  @Size(max = 50, message = "El nombre puede contener hasta 50 caracteres.")
  private String nombre;
}
