package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de una instancia de ficha")
public class InstanciaResponseDto {
    @Schema(description = "ID de la instancia", example = "1")
    private Long id;

    @Schema(description = "Código de la instancia", example = "1001")
    private Long codigoInstancia;

    @Schema(description = "Título de la instancia", example = "Entrevista inicial")
    private String titulo;

    @Schema(description = "Descripción de la instancia", example = "Primera entrevista con el estudiante")
    private String descripcion;

    @Schema(description = "Indica si la instancia está activa", example = "true")
    private boolean activa;

    @Schema(description = "Fecha y hora de la instancia")
    private LocalDateTime fechaHora;

    @Schema(description = "Comentario confidencial", example = "Información sensible de la instancia")
    private String comentarioConfidencial;

    @Schema(description = "Tipo de instancia", example = "INCIDENCIA")
    private String tipo;

    @Schema(description = "Lugar del hecho (solo para incidencias)", example = "Aula 204")
    private String lugar;

    @Schema(description = "Estudiante asociado a la instancia")
    private EstudianteResponseDto estudiante;

    @Schema(description = "Fecha de creación")
    private LocalDateTime fechaCreacion;

    @Schema(description = "Fecha de última modificación")
    private LocalDateTime fechaModificacion;
}
