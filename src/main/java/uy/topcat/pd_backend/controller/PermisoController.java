package uy.topcat.pd_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uy.topcat.pd_backend.dto.PermisoRequestDto;
import uy.topcat.pd_backend.dto.PermisoResponseDto;
import uy.topcat.pd_backend.service.PermisoService;

/**
 * Gestión del catálogo de permisos. Protegido a nivel de método (no se agrega regla en
 * SecurityConfig) para que solo ADMIN/FUNCIONARIO operen sobre los permisos.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/permiso/v1")
@PreAuthorize("hasAnyRole('ADMIN','FUNCIONARIO')")
@Tag(name = "Permisos", description = "Catálogo de permisos para roles personalizados (ADMIN/FUNCIONARIO)")
public class PermisoController {

    private final PermisoService permisoService;

    @Operation(summary = "Crear permiso")
    @PostMapping
    public PermisoResponseDto crear(@Valid @RequestBody PermisoRequestDto dto) {
        return permisoService.crear(dto);
    }

    @Operation(summary = "Listar permisos")
    @GetMapping
    public List<PermisoResponseDto> listar() {
        return permisoService.listar();
    }

    @Operation(summary = "Obtener permiso por ID")
    @GetMapping("/{id}")
    public PermisoResponseDto buscarPorId(@PathVariable Long id) {
        return permisoService.buscarPorId(id);
    }

    @Operation(summary = "Actualizar permiso")
    @PutMapping("/{id}")
    public PermisoResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody PermisoRequestDto dto) {
        return permisoService.actualizar(id, dto);
    }

    @Operation(summary = "Eliminar permiso")
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        permisoService.eliminar(id);
    }
}
