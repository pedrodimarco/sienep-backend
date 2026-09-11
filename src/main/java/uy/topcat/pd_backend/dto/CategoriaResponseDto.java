package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de una categoría")
public class CategoriaResponseDto {

  @Schema(description = "ID de la categoría", example = "1")
  private Long id;

  @Schema(description = "Nombre de la categoría", example = "Documentación")
  private String nombre;
}
