package uy.topcat.pd_backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Respuesta con datos del estudiante")
public class EstudianteResponseDto {

  @Schema(description = "ID del estudiante", example = "1")
  private Long id;

  @Schema(description = "Nombre del estudiante", example = "Juan")
  private String nombre;

  @Schema(description = "Apellido del estudiante", example = "Pérez")
  private String apellido;

  @Schema(description = "Cédula de identidad", example = "12345678")
  private String cedula;

  @Schema(description = "Email del estudiante", example = "juan.perez@correo.com")
  private String email;

  @Schema(description = "Fecha de nacimiento", example = "2000-03-15")
  private LocalDate fechaNacimiento;

  @Schema(description = "Sede del estudiante", example = "Montevideo")
  private String sede;

  @Schema(description = "Departamento del estudiante", example = "Montevideo")
  private String departamento;

  @Schema(description = "Dirección (solo ADMIN/FUNCIONARIO)", example = "Av. Italia 1234")
  private String direccion;

  @Schema(description = "Sistema de salud (solo ADMIN/FUNCIONARIO)", example = "MSP")
  private String sistemaSalud;

  @Schema(description = "Motivo de derivación (solo ADMIN/FUNCIONARIO)", example = "Problemas de aprendizaje")
  private String motivoDerivacion;

  @Schema(description = "Observaciones (solo ADMIN/FUNCIONARIO)", example = "Requiere seguimiento semanal")
  private String observaciones;

  @Schema(description = "Observaciones confidenciales (solo ADMIN/FUNCIONARIO)", example = "Información sensible")
  private String observacionesConfidenciales;
}
