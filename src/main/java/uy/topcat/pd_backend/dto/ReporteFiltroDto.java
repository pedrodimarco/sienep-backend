package uy.topcat.pd_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Criterios de un reporte RF30. Todos los campos son opcionales: el reporte se acota
 * por período ({@code desde}/{@code hasta}, sobre la fecha de la instancia) y/o por
 * carrera, grupo o alumno. Sin filtros, devuelve los totales globales del sistema.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReporteFiltroDto {

    @Schema(description = "Inicio del período (inclusive), sobre la fecha de la instancia", example = "2026-01-01")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate desde;

    @Schema(description = "Fin del período (inclusive), sobre la fecha de la instancia", example = "2026-03-31")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hasta;

    @Schema(description = "Id de la carrera a filtrar", example = "1")
    private Long idCarrera;

    @Schema(description = "Id del grupo a filtrar", example = "1")
    private Long idGrupo;

    @Schema(description = "Id del alumno a filtrar", example = "1")
    private Long idEstudiante;
}
