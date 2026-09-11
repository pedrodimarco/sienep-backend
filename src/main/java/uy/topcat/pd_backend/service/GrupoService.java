package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.GrupoRequestDto;
import uy.topcat.pd_backend.dto.GrupoResponseDto;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.GrupoMapper;
import uy.topcat.pd_backend.model.Grupo;
import uy.topcat.pd_backend.repository.CarreraRepository;
import uy.topcat.pd_backend.repository.GrupoRepository;

@Service
@RequiredArgsConstructor
public class GrupoService {

  private final GrupoRepository grupoRepository;

  private final CarreraRepository carreraRepository;

  private final GrupoMapper grupoMapper;

  @Auditable(operacion = Operacion.ALTA, entidad = "Grupo")
  public GrupoResponseDto crear(GrupoRequestDto dto) {
    if (!carreraRepository.existsById(dto.getIdCarrera())) {
      throw new NotFoundException("Carrera no encontrada");
    }

    Grupo grupo = grupoMapper.toEntity(dto);
    grupo.setActivo(true);

    return grupoMapper.toResponse(grupoRepository.save(grupo));
  }

  public List<GrupoResponseDto> listarActivos() {
    return grupoMapper.toResponseList(grupoRepository.findAllByActivoTrue());
  }

  public GrupoResponseDto buscarPorId(Long id) {
    Grupo grupo = grupoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Grupo no encontrado"));

    return grupoMapper.toResponse(grupo);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Grupo")
  public GrupoResponseDto actualizar(Long id, GrupoRequestDto dto) {
    Grupo grupo = grupoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Grupo no encontrado"));

    if (!carreraRepository.existsById(dto.getIdCarrera())) {
      throw new NotFoundException("Carrera no encontrada");
    }

    grupoMapper.updateEntity(dto, grupo);

    return grupoMapper.toResponse(grupoRepository.save(grupo));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Grupo")
  public void eliminar(Long id) {
    Grupo grupo = grupoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Grupo no encontrado"));

    grupo.setActivo(false);

    grupoRepository.save(grupo);
  }
}
