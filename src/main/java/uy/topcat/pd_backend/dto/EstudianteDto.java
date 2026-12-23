package uy.topcat.pd_backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import uy.topcat.pd_backend.validation.ValidAge;
import uy.topcat.pd_backend.validation.ValidCI;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para crear un nuevo estudiante")
public class EstudianteDto implements Serializable {

  @Schema(description = "Nombre del estudiante", example = "Juan")
  @NotBlank(message = "El nombre es obligatorio.")
  @Size(max = 50, message = "El nombre puede contener hasta 50 caracteres.")
  @Pattern(regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ ]+$", message = "El nombre solo puede contener letras y espacios.")
  private String nombre;

  @Schema(description = "Apellido del estudiante", example = "Pérez")
  @NotBlank(message = "El apellido es obligatorio.")
  @Size(max = 50, message = "El apellido puede contener hasta 50 caracteres.")
  @Pattern(regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ ]+$", message = "El apellido solo puede contener letras y espacios.")
  private String apellido;

  @Schema(description = "Email del estudiante", example = "juan.perez@correo.com")
  @Email(message = "Email inválido.")
  @NotBlank(message = "El email es obligatorio.")
  private String email;

  @Schema(
      description = "Cédula de identidad uruguaya (6 a 8 dígitos, solo números sin puntos ni guión)",
      example = "12345672")
  @NotBlank(message = "La cédula es obligatoria.")
  @Size(min = 6, max = 8, message = "La cédula debe tener entre 6 y 8 dígitos.")
  @ValidCI
  private String cedula;

  @Schema(description = "Contraseña (8-20 caracteres)", example = "contraseñaSegura1")
  @NotBlank(message = "La contraseña es obligatoria.")
  @Size(min = 8, max = 20, message = "La contraseña debe tener entre 8 y 20 caracteres")
  private String password;

  @Schema(description = "Fecha de nacimiento (dd/MM/yyyy)", example = "15/03/2000")
  @NotNull(message = "La fecha de nacimiento es obligatoria.")
  @Past(message = "La fecha de nacimiento debe ser anterior a la fecha actual.")
  @ValidAge
  @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd/MM/yyyy")
  private LocalDate fechaNacimiento;

}
