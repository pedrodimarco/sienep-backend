package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de un ITR")
public class ItrResponseDto {

  @Schema(description = "ID del ITR", example = "1")
  private Long id;

  @Schema(description = "Nombre del ITR", example = "ITR Suroeste")
  private String nombre;
}
