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
import uy.topcat.pd_backend.dto.CategoriaRequestDto;
import uy.topcat.pd_backend.dto.CategoriaResponseDto;
import uy.topcat.pd_backend.service.CategoriaService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/categoria/v1")
@Tag(name = "Categorías", description = "Gestión de categorías de instancias (ADMIN/FUNCIONARIO)")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @Operation(summary = "Crear categoría")
    @PostMapping
    public CategoriaResponseDto crear(@Valid @RequestBody CategoriaRequestDto dto) {
        return categoriaService.crear(dto);
    }

    @Operation(summary = "Listar categorías")
    @GetMapping
    public List<CategoriaResponseDto> listar() {
        return categoriaService.listar();
    }

    @Operation(summary = "Obtener categoría por ID")
    @GetMapping("/{id}")
    public CategoriaResponseDto buscarPorId(@PathVariable Long id) {
        return categoriaService.buscarPorId(id);
    }

    @Operation(summary = "Actualizar categoría")
    @PutMapping("/{id}")
    public CategoriaResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequestDto dto) {
        return categoriaService.actualizar(id, dto);
    }

    @Operation(summary = "Eliminar categoría")
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        categoriaService.eliminar(id);
    }
}
