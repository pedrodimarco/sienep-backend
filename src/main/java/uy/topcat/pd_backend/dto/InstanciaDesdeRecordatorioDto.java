package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Datos para crear una instancia a partir de un recordatorio. El título, la fecha y el
 * estudiante se toman del recordatorio; estos campos completan el resto de la instancia.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para generar una instancia desde un recordatorio")
public class InstanciaDesdeRecordatorioDto {

    @Schema(description = "Código de la nueva instancia", example = "2001")
    @NotNull(message = "El código es obligatorio.")
    private Long codigoInstancia;

    @Schema(description = "Descripción de la instancia", example = "Seguimiento generado desde recordatorio")
    @NotBlank(message = "La descripción es obligatoria.")
    private String descripcion;

    @Schema(description = "Comentario confidencial", example = "Información sensible")
    @NotBlank(message = "El comentario confidencial es obligatorio.")
    private String comentarioConfidencial;
}
