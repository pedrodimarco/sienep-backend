package uy.topcat.pd_backend.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
@Transactional(readOnly = true)
public class RolService {

  private final RolRepository rolRepository;

  private final PermisoRepository permisoRepository;

  private final RolMapper rolMapper;

  @Transactional
  @Auditable(operacion = Operacion.ALTA, entidad = "Rol")
  public RolResponseDto crear(RolRequestDto dto) {
    String nombre = normalizarNombre(dto.getNombre());
    if (Rol.NOMBRES_SISTEMA.contains(nombre)) {
      throw new BusinessException("El nombre está reservado para un rol del sistema.");
    }
    validarNombreDisponible(nombre, null);

    Rol rol = rolMapper.toEntity(new RolRequestDto(nombre));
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

  @Transactional
  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Rol")
  public RolResponseDto actualizar(Long id, RolRequestDto dto) {
    Rol rol = rolRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Rol no encontrado"));

    String nombre = normalizarNombre(dto.getNombre());
    if (rol.esSistema() && !nombre.equals(rol.getNombre())) {
      throw new BusinessException("No se puede renombrar un rol del sistema.");
    }
    if (!rol.esSistema() && Rol.NOMBRES_SISTEMA.contains(nombre)) {
      throw new BusinessException("El nombre está reservado para un rol del sistema.");
    }
    validarNombreDisponible(nombre, id);
    rolMapper.updateEntity(new RolRequestDto(nombre), rol);

    return rolMapper.toResponse(rolRepository.save(rol));
  }

  @Transactional
  @Auditable(operacion = Operacion.BAJA, entidad = "Rol")
  public void eliminar(Long id) {
    Rol rol = rolRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Rol no encontrado"));

    if (rol.esSistema()) {
      throw new BusinessException("No se puede dar de baja un rol del sistema.");
    }
    rol.setActivo(false);

    rolRepository.save(rol);
  }

  /** Reemplaza el conjunto de permisos del rol por los indicados (roles personalizados). */
  @Transactional
  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Rol")
  public RolResponseDto asignarPermisos(Long id, Set<Long> idsPermiso) {
    Rol rol = rolRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Rol no encontrado"));

    if (idsPermiso == null || idsPermiso.stream().anyMatch(java.util.Objects::isNull)) {
      throw new BusinessException("La lista de permisos no es válida.");
    }
    if ("INVITADO".equals(rol.getNombre()) && !idsPermiso.isEmpty()) {
      throw new BusinessException("INVITADO solo puede acceder a su propia cuenta.");
    }
    Set<Permiso> permisos = new HashSet<>(permisoRepository.findAllById(idsPermiso));
    if (permisos.size() != idsPermiso.size()) {
      throw new NotFoundException("Uno o más permisos no existen");
    }

    rol.setPermisos(permisos);

    return rolMapper.toResponse(rolRepository.save(rol));
  }

  private String normalizarNombre(String nombre) {
    if (nombre == null || nombre.isBlank()) {
      throw new BusinessException("El nombre del rol debe tener entre 1 y 50 caracteres.");
    }
    String normalizado = nombre.trim().toUpperCase(Locale.ROOT);
    if (normalizado.length() > 50) {
      throw new BusinessException("El nombre del rol debe tener entre 1 y 50 caracteres.");
    }
    return normalizado;
  }

  private void validarNombreDisponible(String nombre, Long excluir) {
    if (rolRepository.existeNombreNormalizado(nombre, excluir)) {
      throw new BusinessException("Ya existe un rol con ese nombre.");
    }
  }
}
