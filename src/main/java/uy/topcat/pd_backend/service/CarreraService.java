package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.CarreraRequestDto;
import uy.topcat.pd_backend.dto.CarreraResponseDto;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.CarreraMapper;
import uy.topcat.pd_backend.model.Carrera;
import uy.topcat.pd_backend.repository.CarreraRepository;

@Service
@RequiredArgsConstructor
public class CarreraService {

  private final CarreraRepository carreraRepository;

  private final CarreraMapper carreraMapper;



  @Auditable(operacion = Operacion.ALTA, entidad = "Carrera")
  public CarreraResponseDto crear(CarreraRequestDto dto) {
    Carrera carrera = carreraMapper.toEntity(dto);
    carrera.setActivo(true);

    return carreraMapper.toResponse(carreraRepository.save(carrera));
  }

  public List<CarreraResponseDto> listarActivos() {
    return carreraMapper.toResponseList(carreraRepository.findAllByActivoTrue());
  }

  public CarreraResponseDto buscarPorId(Long id) {
    Carrera carrera = carreraRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Carrera no encontrada"));

    return carreraMapper.toResponse(carrera);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Carrera")
  public CarreraResponseDto actualizar(Long id, CarreraRequestDto dto) {
    Carrera carrera = carreraRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Carrera no encontrada"));

    carreraMapper.updateEntity(dto, carrera);

    return carreraMapper.toResponse(carreraRepository.save(carrera));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Carrera")
  public void eliminar(Long id) {
    Carrera carrera = carreraRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Carrera no encontrada"));

    carrera.setActivo(false);

    carreraRepository.save(carrera);
  }
}
