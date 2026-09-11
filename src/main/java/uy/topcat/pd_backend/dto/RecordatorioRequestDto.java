package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import uy.topcat.pd_backend.model.FrecuenciaRecordatorio;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para crear o actualizar un recordatorio")
public class RecordatorioRequestDto {

  @Schema(description = "Código del recordatorio", example = "5001")
  @NotNull(message = "El código de recordatorio es obligatorio.")
  private Long codRecordatorio;

  @Schema(description = "Título del recordatorio (máx. 150 caracteres)", example = "Reunión de seguimiento")
  @NotBlank(message = "El título es obligatorio.")
  @Size(max = 150, message = "El título puede contener hasta 150 caracteres.")
  private String titulo;

  @Schema(description = "Fecha y hora del recordatorio", example = "2025-04-10T10:00:00")
  @NotNull(message = "La fecha y hora es obligatoria.")
  private LocalDateTime fechaHora;

  @Schema(description = "ID de la instancia asociada", example = "1")
  @NotNull(message = "La instancia es obligatoria.")
  private Long idInstancia;

  @Schema(description = "Frecuencia de repetición. Si se omite, se asume NINGUNA.", example = "SEMANAL")
  private FrecuenciaRecordatorio frecuencia;

  @Schema(description = "Fecha de fin de la recurrencia (opcional)", example = "2025-12-31T10:00:00")
  private LocalDateTime fechaFin;

  @Schema(description = "ID del tipo de recordatorio (opcional)", example = "1")
  private Long idTipoRecordatorio;
}
