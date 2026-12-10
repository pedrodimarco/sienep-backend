package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos de la cuenta autenticada, sin credenciales")
public record CuentaPropiaResponseDto(Long id, String nombre, String apellido, String email, String rol) {}
