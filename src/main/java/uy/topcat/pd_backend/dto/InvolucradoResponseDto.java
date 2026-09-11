package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de un involucrado")
public class InvolucradoResponseDto {

  @Schema(description = "ID del involucrado", example = "1")
  private Long id;

  @Schema(description = "Nombre del involucrado", example = "Carlos López")
  private String nombre;

  @Schema(description = "ID de la incidencia asociada", example = "1")
  private Long idIncidencia;
}
