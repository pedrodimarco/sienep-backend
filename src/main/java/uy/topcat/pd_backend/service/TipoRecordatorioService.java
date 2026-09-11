package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.TipoRecordatorioRequestDto;
import uy.topcat.pd_backend.dto.TipoRecordatorioResponseDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.TipoRecordatorioMapper;
import uy.topcat.pd_backend.model.TipoRecordatorio;
import uy.topcat.pd_backend.repository.RecordatorioRepository;
import uy.topcat.pd_backend.repository.TipoRecordatorioRepository;

@Service
@RequiredArgsConstructor
public class TipoRecordatorioService {

  private final TipoRecordatorioRepository tipoRecordatorioRepository;

  private final RecordatorioRepository recordatorioRepository;

  private final TipoRecordatorioMapper tipoRecordatorioMapper;

  @Auditable(operacion = Operacion.ALTA, entidad = "TipoRecordatorio")
  public TipoRecordatorioResponseDto crear(TipoRecordatorioRequestDto dto) {
    if (tipoRecordatorioRepository.existsByNombreIgnoreCase(dto.getNombre())) {
      throw new BusinessException("Ya existe un tipo de recordatorio con ese nombre");
    }

    TipoRecordatorio tipoRecordatorio = tipoRecordatorioMapper.toEntity(dto);

    return tipoRecordatorioMapper.toResponse(tipoRecordatorioRepository.save(tipoRecordatorio));
  }

  public List<TipoRecordatorioResponseDto> listar() {
    return tipoRecordatorioMapper.toResponseList(tipoRecordatorioRepository.findAll());
  }

  public TipoRecordatorioResponseDto buscarPorId(Long id) {
    TipoRecordatorio tipoRecordatorio = tipoRecordatorioRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Tipo de recordatorio no encontrado"));

    return tipoRecordatorioMapper.toResponse(tipoRecordatorio);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "TipoRecordatorio")
  public TipoRecordatorioResponseDto actualizar(Long id, TipoRecordatorioRequestDto dto) {
    TipoRecordatorio tipoRecordatorio = tipoRecordatorioRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Tipo de recordatorio no encontrado"));

    if (tipoRecordatorioRepository.existsByNombreIgnoreCaseAndIdNot(dto.getNombre(), id)) {
      throw new BusinessException("Ya existe un tipo de recordatorio con ese nombre");
    }

    tipoRecordatorioMapper.updateEntity(dto, tipoRecordatorio);

    return tipoRecordatorioMapper.toResponse(tipoRecordatorioRepository.save(tipoRecordatorio));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "TipoRecordatorio")
  public void eliminar(Long id) {
    if (!tipoRecordatorioRepository.existsById(id)) {
      throw new NotFoundException("Tipo de recordatorio no encontrado");
    }

    if (recordatorioRepository.existsByTipoId(id)) {
      throw new BusinessException("No se puede eliminar: hay recordatorios que usan este tipo");
    }

    tipoRecordatorioRepository.deleteById(id);
  }
}
