package uy.topcat.pd_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uy.topcat.pd_backend.dto.AuditoriaFiltroDto;
import uy.topcat.pd_backend.dto.AuditoriaResponseDto;
import uy.topcat.pd_backend.service.AuditoriaService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auditoria/v1")
@Tag(name = "Auditoría", description = "Consulta de la bitácora de auditoría (solo ADMIN)")
@SecurityRequirement(name = "bearerAuth")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @Operation(
            summary = "Listar registros de auditoría",
            description = "Devuelve los registros ordenados del más reciente al más antiguo. El "
                    + "período (fechaInicio/fechaFin, inclusive) es opcional: sin filtros devuelve "
                    + "toda la bitácora. La fecha de inicio no puede ser posterior a la fecha actual "
                    + "y la de fin no puede ser anterior a la fecha actual.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registros encontrados"),
            @ApiResponse(responseCode = "400",
                    description = "Fechas con formato inválido o fuera de los rangos permitidos",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos de consulta", content = @Content)
    })
    @GetMapping
    public List<AuditoriaResponseDto> listar(@ParameterObject AuditoriaFiltroDto filtro) {
        return auditoriaService.listar(filtro);
    }
}
