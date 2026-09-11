package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.ArchivoRequestDto;
import uy.topcat.pd_backend.dto.ArchivoResponseDto;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.ArchivoMapper;
import uy.topcat.pd_backend.model.Archivo;
import uy.topcat.pd_backend.repository.ArchivoRepository;
import uy.topcat.pd_backend.repository.EstudianteRepository;

@Service
@RequiredArgsConstructor
public class ArchivoService {

  private final ArchivoRepository archivoRepository;

  private final EstudianteRepository estudianteRepository;

  private final ArchivoMapper archivoMapper;

  @Auditable(operacion = Operacion.ALTA, entidad = "Archivo")
  public ArchivoResponseDto crear(ArchivoRequestDto dto) {
    if (!estudianteRepository.existsById(dto.getIdEstudiante())) {
      throw new NotFoundException("Estudiante no encontrado");
    }

    Archivo archivo = archivoMapper.toEntity(dto);

    return archivoMapper.toResponse(archivoRepository.save(archivo));
  }

  public List<ArchivoResponseDto> listar() {
    return archivoMapper.toResponseList(archivoRepository.findAll());
  }

  public List<ArchivoResponseDto> listarPorEstudiante(Long idEstudiante) {
    return archivoMapper.toResponseList(archivoRepository.findAllByEstudianteId(idEstudiante));
  }

  public ArchivoResponseDto buscarPorId(Long id) {
    Archivo archivo = archivoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Archivo no encontrado"));

    return archivoMapper.toResponse(archivo);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Archivo")
  public ArchivoResponseDto actualizar(Long id, ArchivoRequestDto dto) {
    Archivo archivo = archivoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Archivo no encontrado"));

    if (!estudianteRepository.existsById(dto.getIdEstudiante())) {
      throw new NotFoundException("Estudiante no encontrado");
    }

    archivoMapper.updateEntity(dto, archivo);

    return archivoMapper.toResponse(archivoRepository.save(archivo));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Archivo")
  public void eliminar(Long id) {
    if (!archivoRepository.existsById(id)) {
      throw new NotFoundException("Archivo no encontrado");
    }

    archivoRepository.deleteById(id);
  }
}
