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
import uy.topcat.pd_backend.dto.TelefonoRequestDto;
import uy.topcat.pd_backend.dto.TelefonoResponseDto;
import uy.topcat.pd_backend.service.TelefonoService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/telefono/v1")
@Tag(name = "Teléfonos", description = "Gestión de teléfonos de estudiantes (ADMIN/FUNCIONARIO)")
public class TelefonoController {

    private final TelefonoService telefonoService;

    @Operation(summary = "Crear teléfono")
    @PostMapping
    public TelefonoResponseDto crear(@Valid @RequestBody TelefonoRequestDto dto) {
        return telefonoService.crear(dto);
    }

    @Operation(summary = "Listar teléfonos activos")
    @GetMapping
    public List<TelefonoResponseDto> listarActivos() {
        return telefonoService.listarActivos();
    }

    @Operation(summary = "Listar teléfonos por estudiante")
    @GetMapping("/estudiante/{idEstudiante}")
    public List<TelefonoResponseDto> listarPorEstudiante(@PathVariable Long idEstudiante) {
        return telefonoService.listarPorEstudiante(idEstudiante);
    }

    @Operation(summary = "Obtener teléfono por ID")
    @GetMapping("/{id}")
    public TelefonoResponseDto buscarPorId(@PathVariable Long id) {
        return telefonoService.buscarPorId(id);
    }

    @Operation(summary = "Actualizar teléfono")
    @PutMapping("/{id}")
    public TelefonoResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody TelefonoRequestDto dto) {
        return telefonoService.actualizar(id, dto);
    }

    @Operation(summary = "Dar de baja un teléfono (baja lógica)")
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        telefonoService.eliminar(id);
    }
}
