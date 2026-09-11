package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de un tipo de recordatorio")
public class TipoRecordatorioResponseDto {

  @Schema(description = "ID del tipo de recordatorio", example = "1")
  private Long id;

  @Schema(description = "Nombre del tipo de recordatorio", example = "SEGUIMIENTO")
  private String nombre;
}
