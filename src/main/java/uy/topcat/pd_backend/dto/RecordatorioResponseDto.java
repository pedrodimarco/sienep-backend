package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import uy.topcat.pd_backend.model.FrecuenciaRecordatorio;

@Getter
@Setter
@Schema(description = "Respuesta con datos de un recordatorio")
public class RecordatorioResponseDto {

  @Schema(description = "ID del recordatorio", example = "1")
  private Long id;

  @Schema(description = "Código del recordatorio", example = "5001")
  private Long codRecordatorio;

  @Schema(description = "Título del recordatorio", example = "Reunión de seguimiento")
  private String titulo;

  @Schema(description = "Fecha y hora del recordatorio")
  private LocalDateTime fechaHora;

  @Schema(description = "Indica si el recordatorio está activo", example = "true")
  private Boolean activo;

  @Schema(description = "ID de la instancia asociada", example = "1")
  private Long idInstancia;

  @Schema(description = "Frecuencia de repetición", example = "SEMANAL")
  private FrecuenciaRecordatorio frecuencia;

  @Schema(description = "Fecha de fin de la recurrencia", example = "2025-12-31T10:00:00")
  private LocalDateTime fechaFin;

  @Schema(description = "ID del tipo de recordatorio", example = "1")
  private Long idTipoRecordatorio;
}
