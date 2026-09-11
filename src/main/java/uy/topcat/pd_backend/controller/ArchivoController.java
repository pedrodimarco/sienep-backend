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
import uy.topcat.pd_backend.dto.ArchivoRequestDto;
import uy.topcat.pd_backend.dto.ArchivoResponseDto;
import uy.topcat.pd_backend.service.ArchivoService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/archivo/v1")
@Tag(name = "Archivos", description = "Archivos adjuntos a la ficha del estudiante, p.ej. informes médicos (RF09)")
public class ArchivoController {

    private final ArchivoService archivoService;

    @Operation(summary = "Adjuntar archivo",
        description = "Registra un archivo (informe médico u otro documento) asociado a un estudiante")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Archivo adjuntado",
            content = @Content(schema = @Schema(implementation = ArchivoResponseDto.class))),
        @ApiResponse(responseCode = "404", description = "Estudiante no encontrado"),
        @ApiResponse(responseCode = "400", description = "Datos inválidos")
    })
    @PostMapping
    public ArchivoResponseDto crear(@Valid @RequestBody ArchivoRequestDto dto) {
        return archivoService.crear(dto);
    }

    @Operation(summary = "Listar archivos")
    @ApiResponse(responseCode = "200", description = "Lista de archivos")
    @GetMapping
    public List<ArchivoResponseDto> listar() {
        return archivoService.listar();
    }

    @Operation(summary = "Obtener archivo por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Archivo encontrado",
            content = @Content(schema = @Schema(implementation = ArchivoResponseDto.class))),
        @ApiResponse(responseCode = "404", description = "Archivo no encontrado")
    })
    @GetMapping("/{id}")
    public ArchivoResponseDto buscarPorId(@PathVariable Long id) {
        return archivoService.buscarPorId(id);
    }

    @Operation(summary = "Listar archivos de un estudiante",
        description = "Retorna los archivos adjuntos a la ficha del estudiante indicado")
    @ApiResponse(responseCode = "200", description = "Archivos del estudiante")
    @GetMapping("/estudiante/{idEstudiante}")
    public List<ArchivoResponseDto> listarPorEstudiante(@PathVariable Long idEstudiante) {
        return archivoService.listarPorEstudiante(idEstudiante);
    }

    @Operation(summary = "Actualizar archivo")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Archivo actualizado",
            content = @Content(schema = @Schema(implementation = ArchivoResponseDto.class))),
        @ApiResponse(responseCode = "404", description = "Archivo o estudiante no encontrado"),
        @ApiResponse(responseCode = "400", description = "Datos inválidos")
    })
    @PutMapping("/{id}")
    public ArchivoResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody ArchivoRequestDto dto) {
        return archivoService.actualizar(id, dto);
    }

    @Operation(summary = "Eliminar archivo")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Archivo eliminado"),
        @ApiResponse(responseCode = "404", description = "Archivo no encontrado")
    })
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        archivoService.eliminar(id);
    }
}
