package uy.topcat.pd_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uy.topcat.pd_backend.dto.InstanciaDesdeRecordatorioDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;
import uy.topcat.pd_backend.dto.RecordatorioRequestDto;
import uy.topcat.pd_backend.dto.RecordatorioResponseDto;
import uy.topcat.pd_backend.service.RecordatorioService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/recordatorio/v1")
@Tag(name = "Recordatorios", description = "CRUD de recordatorios asociados a instancias")
public class RecordatorioController {

    private final RecordatorioService recordatorioService;

    @Operation(summary = "Crear recordatorio", description = "Crea un nuevo recordatorio asociado a una instancia")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Recordatorio creado",
            content = @Content(schema = @Schema(implementation = RecordatorioResponseDto.class))),
        @ApiResponse(responseCode = "400", description = "Datos inválidos")
    })
    @PostMapping
    public RecordatorioResponseDto crear(@Valid @RequestBody RecordatorioRequestDto dto) {
        return recordatorioService.crear(dto);
    }

    @Operation(summary = "Listar recordatorios activos", description = "Retorna todos los recordatorios activos")
    @ApiResponse(responseCode = "200", description = "Lista de recordatorios activos")
    @GetMapping
    public List<RecordatorioResponseDto> listarActivos() {
        return recordatorioService.listarActivos();
    }

    @Operation(summary = "Obtener recordatorio por ID", description = "Retorna un recordatorio por su ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Recordatorio encontrado",
            content = @Content(schema = @Schema(implementation = RecordatorioResponseDto.class))),
        @ApiResponse(responseCode = "404", description = "Recordatorio no encontrado")
    })
    @GetMapping("/{id}")
    public RecordatorioResponseDto buscarPorId(@PathVariable Long id) {
        return recordatorioService.buscarPorId(id);
    }

    @Operation(summary = "Actualizar recordatorio", description = "Actualiza los datos de un recordatorio existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Recordatorio actualizado",
            content = @Content(schema = @Schema(implementation = RecordatorioResponseDto.class))),
        @ApiResponse(responseCode = "404", description = "Recordatorio no encontrado"),
        @ApiResponse(responseCode = "400", description = "Datos inválidos")
    })
    @PutMapping("/{id}")
    public RecordatorioResponseDto actualizar(@PathVariable Long id,
                                              @Valid @RequestBody RecordatorioRequestDto dto) {
        return recordatorioService.actualizar(id, dto);
    }

    @Operation(summary = "Eliminar recordatorio", description = "Elimina un recordatorio del sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Recordatorio eliminado"),
        @ApiResponse(responseCode = "404", description = "Recordatorio no encontrado")
    })
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        recordatorioService.eliminar(id);
    }

    @Operation(summary = "Crear instancia desde recordatorio",
        description = "Genera una nueva instancia tomando título, fecha y estudiante del recordatorio")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Instancia creada",
            content = @Content(schema = @Schema(implementation = InstanciaResponseDto.class))),
        @ApiResponse(responseCode = "404", description = "Recordatorio no encontrado"),
        @ApiResponse(responseCode = "400", description = "Datos inválidos")
    })
    @PostMapping("/{id}/instancia")
    public InstanciaResponseDto crearInstancia(@PathVariable Long id,
                                               @Valid @RequestBody InstanciaDesdeRecordatorioDto dto) {
        return recordatorioService.crearInstanciaDesdeRecordatorio(id, dto);
    }
}
