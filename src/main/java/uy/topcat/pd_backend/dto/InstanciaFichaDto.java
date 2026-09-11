package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para crear una instancia desde la ficha de un estudiante. El estudiante se toma del path.")
public class InstanciaFichaDto {

    @Schema(description = "Código de la instancia", example = "1001")
    @NotNull(message = "El código es obligatorio.")
    private Long codigoInstancia;

    @Schema(description = "Título de la instancia", example = "Entrevista inicial")
    @NotBlank(message = "El título es obligatorio.")
    private String titulo;

    @Schema(description = "Descripción de la instancia", example = "Primera entrevista con el estudiante")
    @NotBlank(message = "La descripción es obligatoria.")
    private String descripcion;

    @Schema(description = "Indica si la instancia está activa", example = "true")
    @NotNull(message = "El campo activa es obligatorio")
    private Boolean activa;

    @Schema(description = "Comentario confidencial", example = "Información sensible")
    @NotBlank(message = "El comentario confidencial es obligatorio.")
    private String comentarioConfidencial;
}
