package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de un teléfono")
public class TelefonoResponseDto {

  @Schema(description = "ID del teléfono", example = "1")
  private Long id;

  @Schema(description = "Número de teléfono", example = "+598 99 123 456")
  private String numero;

  @Schema(description = "Indica si el teléfono está activo", example = "true")
  private Boolean activo;

  @Schema(description = "ID del estudiante asociado", example = "1")
  private Long idEstudiante;
}
