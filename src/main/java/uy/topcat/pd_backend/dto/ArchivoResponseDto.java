package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Respuesta con datos de un archivo")
public class ArchivoResponseDto {

  @Schema(description = "ID del archivo", example = "1")
  private Long id;

  @Schema(description = "Nombre del archivo", example = "documento.pdf")
  private String nombre;

  @Schema(description = "Formato del archivo", example = "pdf")
  private String formato;

  @Schema(description = "URL del archivo", example = "https://bucket.s3.amazonaws.com/documento.pdf")
  private String urlArchivo;

  @Schema(description = "Tamaño del archivo", example = "1.5 MB")
  private String tamanio;

  @Schema(description = "URL de vista previa", example = "https://bucket.s3.amazonaws.com/preview.jpg")
  private String urlVistaPrevia;

  @Schema(description = "ID del estudiante asociado", example = "1")
  private Long idEstudiante;
}
