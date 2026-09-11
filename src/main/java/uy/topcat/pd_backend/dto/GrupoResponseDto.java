package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de un grupo")
public class GrupoResponseDto {

  @Schema(description = "ID del grupo", example = "1")
  private Long id;

  @Schema(description = "Nombre del grupo", example = "Grupo A")
  private String nombre;

  @Schema(description = "Indica si el grupo está activo", example = "true")
  private Boolean activo;

  @Schema(description = "ID de la carrera asociada", example = "1")
  private Long idCarrera;
}
