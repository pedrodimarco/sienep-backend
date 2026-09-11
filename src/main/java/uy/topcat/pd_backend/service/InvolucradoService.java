package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.InvolucradoRequestDto;
import uy.topcat.pd_backend.dto.InvolucradoResponseDto;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.InvolucradoMapper;
import uy.topcat.pd_backend.model.Involucrado;
import uy.topcat.pd_backend.repository.InstanciaRepository;
import uy.topcat.pd_backend.repository.InvolucradoRepository;

@Service
@RequiredArgsConstructor
public class InvolucradoService {

  private final InvolucradoRepository involucradoRepository;
  private final InstanciaRepository instanciaRepository;
  private final InvolucradoMapper involucradoMapper;

  @Auditable(operacion = Operacion.ALTA, entidad = "Involucrado")
  public InvolucradoResponseDto crear(InvolucradoRequestDto dto) {
    if (!instanciaRepository.existsById(dto.getIdIncidencia())) {
      throw new NotFoundException("Incidencia no encontrada");
    }
    Involucrado involucrado = involucradoMapper.toEntity(dto);
    return involucradoMapper.toResponse(involucradoRepository.save(involucrado));
  }

  public List<InvolucradoResponseDto> listar() {
    return involucradoMapper.toResponseList(involucradoRepository.findAll());
  }

  public List<InvolucradoResponseDto> listarPorIncidencia(Long idIncidencia) {
    return involucradoMapper.toResponseList(
        involucradoRepository.findAllByIncidenciaId(idIncidencia));
  }

  public InvolucradoResponseDto buscarPorId(Long id) {
    Involucrado involucrado = involucradoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Involucrado no encontrado"));
    return involucradoMapper.toResponse(involucrado);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Involucrado")
  public InvolucradoResponseDto actualizar(Long id, InvolucradoRequestDto dto) {
    Involucrado involucrado = involucradoRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Involucrado no encontrado"));
    if (!instanciaRepository.existsById(dto.getIdIncidencia())) {
      throw new NotFoundException("Incidencia no encontrada");
    }
    involucradoMapper.updateEntity(dto, involucrado);
    return involucradoMapper.toResponse(involucradoRepository.save(involucrado));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Involucrado")
  public void eliminar(Long id) {
    if (!involucradoRepository.existsById(id)) {
      throw new NotFoundException("Involucrado no encontrado");
    }
    involucradoRepository.deleteById(id);
  }
}
