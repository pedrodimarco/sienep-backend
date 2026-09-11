package uy.topcat.pd_backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import uy.topcat.pd_backend.model.TipoInstancia;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para crear o actualizar una instancia de ficha")
public class InstanciaRequestDto {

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

    @Schema(description = "Comentario confidencial", example = "Información sensible de la instancia")
    @NotBlank(message = "El comentario confidencial es obligatorio.")
    private String comentarioConfidencial;

    @Schema(description = "ID del estudiante asociado", example = "1")
    @NotNull(message = "El estudiante es obligatorio.")
    private Long idEstudiante;

    @Schema(description = "Fecha y hora de la instancia (dd/MM/yyyy HH:mm:ss)", example = "15/03/2025 14:30:00")
    @NotNull(message = "La fecha de la instancia es obligatoria.")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd/MM/yyyy HH:mm:ss")
    private LocalDateTime fechaHora;

    @Schema(description = "Tipo de instancia. Si se omite, se crea una instancia base (comportamiento previo).",
        example = "INCIDENCIA")
    private TipoInstancia tipo;

    @Schema(description = "Lugar del hecho. Obligatorio cuando tipo = INCIDENCIA.", example = "Aula 204")
    private String lugar;

    @Schema(description = "ID de categoría. Obligatorio cuando tipo = COMUN.", example = "1")
    private Long idCategoria;

    @Schema(description = "Nombres de los involucrados (solo para INCIDENCIA).",
        example = "[\"Juan Pérez\", \"María Gómez\"]")
    private List<String> involucrados;
}
