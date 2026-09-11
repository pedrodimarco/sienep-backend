package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO para eventos de calendario")
public class CalendarEventDto {
    @Schema(description = "Título del evento", example = "Entrevista con Juan")
    private String titulo;

    @Schema(description = "Descripción del evento", example = "Primera entrevista")
    private String descripcion;

    @Schema(description = "Fecha y hora del evento")
    private LocalDateTime fechaHora;

    @Schema(description = "Email del usuario asociado", example = "juan@correo.com")
    private String usuarioEmail;

    @Schema(description = "Tipo de entidad relacionada", example = "INSTANCIA")
    private String entidadTipo;

    @Schema(description = "ID de la entidad relacionada", example = "1")
    private Long entidadId;
}
