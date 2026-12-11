package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos de la cuenta autenticada, sin credenciales")
public record CuentaPropiaResponseDto(
        @Schema(example = "42") Long id,
        @Schema(example = "Persona") String nombre,
        @Schema(example = "Ejemplo") String apellido,
        @Schema(example = "usuario@example.invalid") String email,
        @Schema(description = "Único rol activo asignado a la cuenta", example = "INVITADO") String rol) {}
