package uy.topcat.pd_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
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
import uy.topcat.pd_backend.dto.GrupoRequestDto;
import uy.topcat.pd_backend.dto.GrupoResponseDto;
import uy.topcat.pd_backend.service.GrupoService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/grupo/v1")
@Tag(name = "Grupos", description = "Gestión de grupos (ADMIN/FUNCIONARIO)")
public class GrupoController {

    private final GrupoService grupoService;

    @Operation(summary = "Crear grupo")
    @PostMapping
    public GrupoResponseDto crear(@Valid @RequestBody GrupoRequestDto dto) {
        return grupoService.crear(dto);
    }

    @Operation(summary = "Listar grupos activos")
    @GetMapping
    public List<GrupoResponseDto> listarActivos() {
        return grupoService.listarActivos();
    }

    @Operation(summary = "Obtener grupo por ID")
    @GetMapping("/{id}")
    public GrupoResponseDto buscarPorId(@PathVariable Long id) {
        return grupoService.buscarPorId(id);
    }

    @Operation(summary = "Actualizar grupo")
    @PutMapping("/{id}")
    public GrupoResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody GrupoRequestDto dto) {
        return grupoService.actualizar(id, dto);
    }

    @Operation(summary = "Dar de baja un grupo (baja lógica)")
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        grupoService.eliminar(id);
    }
}
