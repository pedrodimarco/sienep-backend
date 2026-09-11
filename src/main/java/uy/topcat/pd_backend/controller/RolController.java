package uy.topcat.pd_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uy.topcat.pd_backend.dto.RolRequestDto;
import uy.topcat.pd_backend.dto.RolResponseDto;
import uy.topcat.pd_backend.service.RolService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rol/v1")
@Tag(name = "Roles", description = "Gestión de roles y asignación de permisos (ADMIN/FUNCIONARIO)")
public class RolController {

    private final RolService rolService;

    @Operation(summary = "Crear rol")
    @PostMapping
    public RolResponseDto crear(@Valid @RequestBody RolRequestDto dto) {
        return rolService.crear(dto);
    }

    @Operation(summary = "Listar roles activos")
    @GetMapping
    public List<RolResponseDto> listarActivos() {
        return rolService.listarActivos();
    }

    @Operation(summary = "Obtener rol por ID")
    @GetMapping("/{id}")
    public RolResponseDto buscarPorId(@PathVariable Long id) {
        return rolService.buscarPorId(id);
    }

    @Operation(summary = "Actualizar rol")
    @PutMapping("/{id}")
    public RolResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody RolRequestDto dto) {
        return rolService.actualizar(id, dto);
    }

    @Operation(summary = "Dar de baja un rol (baja lógica)")
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        rolService.eliminar(id);
    }

    @Operation(summary = "Asignar permisos a un rol",
        description = "Reemplaza el conjunto de permisos del rol por los IDs indicados (roles personalizados)")
    @PutMapping("/{id}/permisos")
    public RolResponseDto asignarPermisos(@PathVariable Long id, @RequestBody Set<Long> idsPermiso) {
        return rolService.asignarPermisos(id, idsPermiso);
    }
}
