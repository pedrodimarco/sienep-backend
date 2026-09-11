package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de una carrera")
public class CarreraResponseDto {

  @Schema(description = "ID de la carrera", example = "1")
  private Long id;

  @Schema(description = "Nombre de la carrera", example = "Licenciatura en Psicología")
  private String nombre;

  @Schema(description = "Indica si la carrera está activa", example = "true")
  private Boolean activo;
}
