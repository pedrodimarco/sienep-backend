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
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Registro de la bitácora de auditoría")
public class AuditoriaResponseDto {

    @Schema(description = "Id del registro", example = "1")
    private Long id;

    @Schema(description = "Email del usuario que ejecutó la operación", example = "admin@example.com")
    private String usuarioEmail;

    @Schema(description = "Operación auditada", example = "ALTA")
    private String operacion;

    @Schema(description = "Entidad afectada", example = "Estudiante")
    private String entidad;

    @Schema(description = "Id de la entidad afectada", example = "42")
    private Long idEntidad;

    @Schema(description = "Detalle de la operación en JSON")
    private String detalle;

    @Schema(description = "Dirección IP de origen", example = "192.168.1.10")
    private String direccionIp;

    @Schema(description = "Fecha y hora del registro", example = "2026-07-15T14:30:00")
    private LocalDateTime fechaHora;

    @Schema(description = "Indica si la operación finalizó con éxito", example = "true")
    private Boolean exitoso;
}
