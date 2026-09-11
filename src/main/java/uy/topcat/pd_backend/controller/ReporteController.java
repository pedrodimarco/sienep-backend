package uy.topcat.pd_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uy.topcat.pd_backend.dto.ReporteFiltroDto;
import uy.topcat.pd_backend.dto.ReporteResponseDto;
import uy.topcat.pd_backend.service.ReportePdfExporter;
import uy.topcat.pd_backend.service.ReporteService;

/**
 * RF30 – Generación de reportes. Los criterios ({@code desde}, {@code hasta}, {@code idCarrera},
 * {@code idGrupo}, {@code idEstudiante}) se reciben como query params y son todos opcionales.
 * El reporte está disponible en JSON y como descarga PDF.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/reporte/v1")
@Tag(name = "Reportes", description = "RF30 – Generación de reportes (solo Equipo Educativo: ADMIN/FUNCIONARIO)")
@SecurityRequirement(name = "bearerAuth")
public class ReporteController {

    private final ReporteService reporteService;
    private final ReportePdfExporter pdfExporter;

    @Operation(
            summary = "Genera el reporte en JSON",
            description = "Métricas consolidadas de instancias, incidencias, comunes y recordatorios, "
                    + "con desglose por carrera y por grupo. Todos los criterios son opcionales: sin "
                    + "filtros devuelve los totales globales. El período acota por la fecha de la instancia.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reporte generado"),
            @ApiResponse(responseCode = "400",
                    description = "Criterios inválidos (p. ej. 'desde' posterior a 'hasta')", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos de consulta", content = @Content),
            @ApiResponse(responseCode = "404",
                    description = "Carrera, grupo o estudiante inexistente", content = @Content)
    })
    @GetMapping
    public ReporteResponseDto generar(@ParameterObject ReporteFiltroDto filtro) {
        return reporteService.generar(filtro);
    }

    @Operation(
            summary = "Genera el reporte en PDF",
            description = "Mismas métricas y filtros que el endpoint JSON, devueltos como archivo PDF descargable.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "PDF generado",
                    content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
                            schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "400",
                    description = "Criterios inválidos (p. ej. 'desde' posterior a 'hasta')", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos de consulta", content = @Content),
            @ApiResponse(responseCode = "404",
                    description = "Carrera, grupo o estudiante inexistente", content = @Content)
    })
    @GetMapping("/pdf")
    public ResponseEntity<byte[]> generarPdf(@ParameterObject ReporteFiltroDto filtro) {
        byte[] pdf = pdfExporter.exportar(reporteService.generar(filtro));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte.pdf\"")
                .body(pdf);
    }
}
