package uy.topcat.pd_backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@Builder
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Respuesta estándar de error de la API")
public class ErrorResponse {

    @Schema(description = "Fecha y hora del error", example = "2026-06-22T14:30:00")
    private final LocalDateTime timestamp;

    @Schema(description = "Código HTTP", example = "400")
    private final int status;

    @Schema(description = "Nombre del estado HTTP", example = "Bad Request")
    private final String error;

    @Schema(description = "Mensaje descriptivo del error", example = "Ya existe un estudiante con esa cédula")
    private final String message;

    @Schema(description = "Ruta de la petición", example = "/api/estudiante/v1")
    private final String path;

    @Schema(description = "Errores de validación por campo (solo en fallos de validación)")
    private final List<FieldErrorItem> fieldErrors;

    public static ErrorResponse of(HttpStatus status, String message, String path) {
        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now()).status(status.value()).error(status.getReasonPhrase())
                .message(message).path(path).build();
    }

    @Getter
    @AllArgsConstructor
    @Schema(description = "Error de validación de un campo puntual")
    public static class FieldErrorItem {

        @Schema(description = "Nombre del campo con error", example = "email")
        private final String field;

        @Schema(description = "Motivo del error", example = "no debe estar vacío")
        private final String message;
    }
}
