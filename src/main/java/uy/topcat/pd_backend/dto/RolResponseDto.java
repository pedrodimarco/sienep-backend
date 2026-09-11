package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de un rol")
public class RolResponseDto {

  @Schema(description = "ID del rol", example = "1")
  private Long id;

  @Schema(description = "Nombre del rol", example = "ADMIN")
  private String nombre;

  @Schema(description = "Indica si el rol está activo", example = "true")
  private Boolean activo;
}
