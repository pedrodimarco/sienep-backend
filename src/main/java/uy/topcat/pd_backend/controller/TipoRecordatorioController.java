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
import uy.topcat.pd_backend.dto.TipoRecordatorioRequestDto;
import uy.topcat.pd_backend.dto.TipoRecordatorioResponseDto;
import uy.topcat.pd_backend.service.TipoRecordatorioService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tipo-recordatorio/v1")
@Tag(name = "Tipos de recordatorio",
    description = "Categorías configurables de recordatorios (RF38-RF40, ADMIN/FUNCIONARIO)")
public class TipoRecordatorioController {

    private final TipoRecordatorioService tipoRecordatorioService;

    @Operation(summary = "Crear tipo de recordatorio (RF38)")
    @PostMapping
    public TipoRecordatorioResponseDto crear(@Valid @RequestBody TipoRecordatorioRequestDto dto) {
        return tipoRecordatorioService.crear(dto);
    }

    @Operation(summary = "Listar tipos de recordatorio")
    @GetMapping
    public List<TipoRecordatorioResponseDto> listar() {
        return tipoRecordatorioService.listar();
    }

    @Operation(summary = "Obtener tipo de recordatorio por ID")
    @GetMapping("/{id}")
    public TipoRecordatorioResponseDto buscarPorId(@PathVariable Long id) {
        return tipoRecordatorioService.buscarPorId(id);
    }

    @Operation(summary = "Actualizar tipo de recordatorio (RF39)")
    @PutMapping("/{id}")
    public TipoRecordatorioResponseDto actualizar(@PathVariable Long id,
        @Valid @RequestBody TipoRecordatorioRequestDto dto) {
        return tipoRecordatorioService.actualizar(id, dto);
    }

    @Operation(summary = "Eliminar tipo de recordatorio (RF40)")
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        tipoRecordatorioService.eliminar(id);
    }
}
