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
import uy.topcat.pd_backend.dto.InvolucradoRequestDto;
import uy.topcat.pd_backend.dto.InvolucradoResponseDto;
import uy.topcat.pd_backend.service.InvolucradoService;

/**
 * Gestión de involucrados en incidencias. Datos del equipo educativo: protegido a nivel de
 * método (no se agrega regla en SecurityConfig) para ADMIN/FUNCIONARIO.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/involucrado/v1")
@PreAuthorize("hasAnyRole('ADMIN','FUNCIONARIO')")
@Tag(name = "Involucrados", description = "Gestión de involucrados en incidencias (ADMIN/FUNCIONARIO)")
public class InvolucradoController {

    private final InvolucradoService involucradoService;

    @Operation(summary = "Registrar involucrado en una incidencia")
    @PostMapping
    public InvolucradoResponseDto crear(@Valid @RequestBody InvolucradoRequestDto dto) {
        return involucradoService.crear(dto);
    }

    @Operation(summary = "Listar todos los involucrados")
    @GetMapping
    public List<InvolucradoResponseDto> listar() {
        return involucradoService.listar();
    }

    @Operation(summary = "Listar involucrados por incidencia")
    @GetMapping("/incidencia/{idIncidencia}")
    public List<InvolucradoResponseDto> listarPorIncidencia(@PathVariable Long idIncidencia) {
        return involucradoService.listarPorIncidencia(idIncidencia);
    }

    @Operation(summary = "Obtener involucrado por ID")
    @GetMapping("/{id}")
    public InvolucradoResponseDto buscarPorId(@PathVariable Long id) {
        return involucradoService.buscarPorId(id);
    }

    @Operation(summary = "Actualizar involucrado")
    @PutMapping("/{id}")
    public InvolucradoResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody InvolucradoRequestDto dto) {
        return involucradoService.actualizar(id, dto);
    }

    @Operation(summary = "Eliminar involucrado")
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        involucradoService.eliminar(id);
    }
}
