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
import uy.topcat.pd_backend.dto.InstanciaRequestDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;
import uy.topcat.pd_backend.service.InstanciaService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/instancia/v1")
@Tag(name = "Instancias", description = "CRUD de instancias de fichas")
public class InstanciaController {

    private final InstanciaService instanciaService;

    @Operation(summary = "Crear instancia", description = "Crea una nueva instancia de ficha")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Instancia creada",
            content = @Content(schema = @Schema(implementation = InstanciaResponseDto.class))),
        @ApiResponse(responseCode = "400", description = "Datos inválidos")
    })
    @PostMapping
    public InstanciaResponseDto crear(@Valid @RequestBody InstanciaRequestDto dto){
        return instanciaService.crear(dto);
    }

    @Operation(summary = "Listar instancias activas", description = "Retorna todas las instancias activas")
    @ApiResponse(responseCode = "200", description = "Lista de instancias activas")
    @GetMapping
    public List<InstanciaResponseDto> listarActivas(){
        return instanciaService.listarActivas();
    }

    @Operation(summary = "Obtener instancia por ID", description = "Retorna una instancia por su ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Instancia encontrada",
            content = @Content(schema = @Schema(implementation = InstanciaResponseDto.class))),
        @ApiResponse(responseCode = "404", description = "Instancia no encontrada")
    })
    @GetMapping("/{id}")
    public InstanciaResponseDto buscarPorId(@PathVariable Long id){
        return instanciaService.buscarPorId(id);
    }

    @Operation(summary = "Listar instancias por estudiante",
        description = "Retorna todas las instancias asociadas a un estudiante")
    @ApiResponse(responseCode = "200", description = "Lista de instancias del estudiante")
    @GetMapping("/estudiante/{idEstudiante}")
    public List<InstanciaResponseDto> listarPorEstudiante(@PathVariable Long idEstudiante){
        return instanciaService.listarPorEstudiante(idEstudiante);
    }

    @Operation(summary = "Historial de incidencias",
        description = "Retorna el historial de incidencias activas (solo ADMIN/FUNCIONARIO)")
    @ApiResponse(responseCode = "200", description = "Historial de incidencias")
    @GetMapping("/incidencias")
    public List<InstanciaResponseDto> listarIncidencias(){
        return instanciaService.listarIncidencias();
    }

    @Operation(summary = "Clonar instancia",
        description = "Crea una copia de la instancia (solo la instancia: nuevo código, activa y fecha actual)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Instancia clonada",
            content = @Content(schema = @Schema(implementation = InstanciaResponseDto.class))),
        @ApiResponse(responseCode = "404", description = "Instancia no encontrada")
    })
    @PostMapping("/{id}/clonar")
    public InstanciaResponseDto clonar(@PathVariable Long id){
        return instanciaService.clonar(id);
    }

    @Operation(summary = "Actualizar instancia", description = "Actualiza los datos de una instancia existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Instancia actualizada",
            content = @Content(schema = @Schema(implementation = InstanciaResponseDto.class))),
        @ApiResponse(responseCode = "404", description = "Instancia no encontrada"),
        @ApiResponse(responseCode = "400", description = "Datos inválidos")
    })
    @PutMapping("/{id}")
    public InstanciaResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody InstanciaRequestDto dto){
        return instanciaService.actualizar(id, dto);
    }

    @Operation(summary = "Eliminar instancia", description = "Elimina una instancia de forma lógica o física")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Instancia eliminada"),
        @ApiResponse(responseCode = "404", description = "Instancia no encontrada")
    })
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id){
        instanciaService.eliminar(id);
    }
}
