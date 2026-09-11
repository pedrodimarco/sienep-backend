package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para subir un archivo")
public class ArchivoRequestDto {

  @Schema(description = "Nombre del archivo (máx. 30 caracteres)", example = "documento.pdf")
  @NotBlank(message = "El nombre es obligatorio.")
  @Size(max = 30, message = "El nombre puede contener hasta 30 caracteres.")
  private String nombre;

  @Schema(description = "Formato del archivo", example = "pdf")
  @NotBlank(message = "El formato es obligatorio.")
  private String formato;

  @Schema(description = "URL del archivo", example = "https://bucket.s3.amazonaws.com/documento.pdf")
  @NotBlank(message = "La URL del archivo es obligatoria.")
  private String urlArchivo;

  @Schema(description = "Tamaño del archivo", example = "1.5 MB")
  @NotBlank(message = "El tamaño es obligatorio.")
  private String tamanio;

  @Schema(description = "URL de vista previa (opcional)", example = "https://bucket.s3.amazonaws.com/preview.jpg")
  private String urlVistaPrevia;

  @Schema(description = "ID del estudiante asociado", example = "1")
  @NotNull(message = "El estudiante es obligatorio.")
  private Long idEstudiante;
}
