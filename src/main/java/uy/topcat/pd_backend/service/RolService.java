package uy.topcat.pd_backend.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.RolRequestDto;
import uy.topcat.pd_backend.dto.RolResponseDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.RolMapper;
import uy.topcat.pd_backend.model.Permiso;
import uy.topcat.pd_backend.model.Rol;
import uy.topcat.pd_backend.repository.PermisoRepository;
import uy.topcat.pd_backend.repository.RolRepository;

@Service
@RequiredArgsConstructor
public class RolService {

  private final RolRepository rolRepository;

  private final PermisoRepository permisoRepository;

  private final RolMapper rolMapper;

  @Auditable(operacion = Operacion.ALTA, entidad = "Rol")
  public RolResponseDto crear(RolRequestDto dto) {
    if (rolRepository.existsByNombre(dto.getNombre())) {
      throw new BusinessException("Ya existe un rol con ese nombre");
    }

    Rol rol = rolMapper.toEntity(dto);
    rol.setActivo(true);

    return rolMapper.toResponse(rolRepository.save(rol));
  }

  public List<RolResponseDto> listarActivos() {
    return rolMapper.toResponseList(rolRepository.findAllByActivoTrue());
  }

  public RolResponseDto buscarPorId(Long id) {
    Rol rol = rolRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Rol no encontrado"));

    return rolMapper.toResponse(rol);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Rol")
  public RolResponseDto actualizar(Long id, RolRequestDto dto) {
    Rol rol = rolRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Rol no encontrado"));

    rolMapper.updateEntity(dto, rol);

    return rolMapper.toResponse(rolRepository.save(rol));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Rol")
  public void eliminar(Long id) {
    Rol rol = rolRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Rol no encontrado"));

    rol.setActivo(false);

    rolRepository.save(rol);
  }

  /** Reemplaza el conjunto de permisos del rol por los indicados (roles personalizados). */
  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Rol")
  public RolResponseDto asignarPermisos(Long id, Set<Long> idsPermiso) {
    Rol rol = rolRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Rol no encontrado"));

    Set<Permiso> permisos = new HashSet<>(permisoRepository.findAllById(idsPermiso));
    if (permisos.size() != idsPermiso.size()) {
      throw new NotFoundException("Uno o más permisos no existen");
    }

    rol.setPermisos(permisos);

    return rolMapper.toResponse(rolRepository.save(rol));
  }
}
