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
import uy.topcat.pd_backend.dto.CarreraRequestDto;
import uy.topcat.pd_backend.dto.CarreraResponseDto;
import uy.topcat.pd_backend.service.CarreraService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/carrera/v1")
@Tag(name = "Carreras", description = "Gestión de carreras (ADMIN/FUNCIONARIO)")
public class CarreraController {

    private final CarreraService carreraService;

    @Operation(summary = "Crear carrera")
    @PostMapping
    public CarreraResponseDto crear(@Valid @RequestBody CarreraRequestDto dto) {
        return carreraService.crear(dto);
    }

    @Operation(summary = "Listar carreras activas")
    @GetMapping
    public List<CarreraResponseDto> listarActivos() {
        return carreraService.listarActivos();
    }

    @Operation(summary = "Obtener carrera por ID")
    @GetMapping("/{id}")
    public CarreraResponseDto buscarPorId(@PathVariable Long id) {
        return carreraService.buscarPorId(id);
    }

    @Operation(summary = "Actualizar carrera")
    @PutMapping("/{id}")
    public CarreraResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody CarreraRequestDto dto) {
        return carreraService.actualizar(id, dto);
    }

    @Operation(summary = "Dar de baja una carrera (baja lógica)")
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        carreraService.eliminar(id);
    }
}
