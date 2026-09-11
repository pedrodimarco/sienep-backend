package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.TelefonoRequestDto;
import uy.topcat.pd_backend.dto.TelefonoResponseDto;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.TelefonoMapper;
import uy.topcat.pd_backend.model.Telefono;
import uy.topcat.pd_backend.repository.EstudianteRepository;
import uy.topcat.pd_backend.repository.TelefonoRepository;

@Service
@RequiredArgsConstructor
public class TelefonoService {

  private final TelefonoRepository telefonoRepository;

  private final EstudianteRepository estudianteRepository;

  private final TelefonoMapper telefonoMapper;

  @Auditable(operacion = Operacion.ALTA, entidad = "Telefono")
  public TelefonoResponseDto crear(TelefonoRequestDto dto) {
    if (!estudianteRepository.existsById(dto.getIdEstudiante())) {
      throw new NotFoundException("Estudiante no encontrado");
    }

    Telefono telefono = telefonoMapper.toEntity(dto);
    telefono.setActivo(true);

    return telefonoMapper.toResponse(telefonoRepository.save(telefono));
  }

  public List<TelefonoResponseDto> listarActivos() {
    return telefonoMapper.toResponseList(telefonoRepository.findAllByActivoTrue());
  }

  public List<TelefonoResponseDto> listarPorEstudiante(Long idEstudiante) {
    return telefonoMapper.toResponseList(telefonoRepository.findAllByEstudianteId(idEstudiante));
  }

  public TelefonoResponseDto buscarPorId(Long id) {
    Telefono telefono = telefonoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Teléfono no encontrado"));

    return telefonoMapper.toResponse(telefono);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Telefono")
  public TelefonoResponseDto actualizar(Long id, TelefonoRequestDto dto) {
    Telefono telefono = telefonoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Teléfono no encontrado"));

    if (!estudianteRepository.existsById(dto.getIdEstudiante())) {
      throw new NotFoundException("Estudiante no encontrado");
    }

    telefonoMapper.updateEntity(dto, telefono);

    return telefonoMapper.toResponse(telefonoRepository.save(telefono));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Telefono")
  public void eliminar(Long id) {
    Telefono telefono = telefonoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Teléfono no encontrado"));

    telefono.setActivo(false);

    telefonoRepository.save(telefono);
  }
}
