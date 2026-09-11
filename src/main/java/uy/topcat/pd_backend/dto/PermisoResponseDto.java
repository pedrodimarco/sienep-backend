package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de un permiso")
public class PermisoResponseDto {

  @Schema(description = "ID del permiso", example = "1")
  private Long id;

  @Schema(description = "Nombre del permiso", example = "VER_FICHA")
  private String nombre;

  @Schema(description = "Categoría del permiso", example = "FICHAS")
  private String categoria;
}
