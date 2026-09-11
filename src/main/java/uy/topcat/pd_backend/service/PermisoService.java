package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.PermisoRequestDto;
import uy.topcat.pd_backend.dto.PermisoResponseDto;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.PermisoMapper;
import uy.topcat.pd_backend.model.Permiso;
import uy.topcat.pd_backend.repository.PermisoRepository;

@Service
@RequiredArgsConstructor
public class PermisoService {

  private final PermisoRepository permisoRepository;
  private final PermisoMapper permisoMapper;

  @Auditable(operacion = Operacion.ALTA, entidad = "Permiso")
  public PermisoResponseDto crear(PermisoRequestDto dto) {
    Permiso permiso = permisoMapper.toEntity(dto);
    return permisoMapper.toResponse(permisoRepository.save(permiso));
  }

  public List<PermisoResponseDto> listar() {
    return permisoMapper.toResponseList(permisoRepository.findAll());
  }

  public PermisoResponseDto buscarPorId(Long id) {
    Permiso permiso = permisoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Permiso no encontrado"));
    return permisoMapper.toResponse(permiso);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Permiso")
  public PermisoResponseDto actualizar(Long id, PermisoRequestDto dto) {
    Permiso permiso = permisoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Permiso no encontrado"));
    permisoMapper.updateEntity(dto, permiso);
    return permisoMapper.toResponse(permisoRepository.save(permiso));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Permiso")
  public void eliminar(Long id) {
    if (!permisoRepository.existsById(id)) {
      throw new NotFoundException("Permiso no encontrado");
    }
    permisoRepository.deleteById(id);
  }
}
