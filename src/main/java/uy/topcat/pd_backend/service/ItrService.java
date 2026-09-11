package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.ItrRequestDto;
import uy.topcat.pd_backend.dto.ItrResponseDto;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.ItrMapper;
import uy.topcat.pd_backend.model.Itr;
import uy.topcat.pd_backend.repository.ItrRepository;

@Service
@RequiredArgsConstructor
public class ItrService {

  private final ItrRepository itrRepository;
  private final ItrMapper itrMapper;

  @Auditable(operacion = Operacion.ALTA, entidad = "Itr")
  public ItrResponseDto crear(ItrRequestDto dto) {
    Itr itr = itrMapper.toEntity(dto);
    return itrMapper.toResponse(itrRepository.save(itr));
  }

  public List<ItrResponseDto> listar() {
    return itrMapper.toResponseList(itrRepository.findAll());
  }

  public ItrResponseDto buscarPorId(Long id) {
    Itr itr = itrRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("ITR no encontrado"));
    return itrMapper.toResponse(itr);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Itr")
  public ItrResponseDto actualizar(Long id, ItrRequestDto dto) {
    Itr itr = itrRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("ITR no encontrado"));
    itrMapper.updateEntity(dto, itr);
    return itrMapper.toResponse(itrRepository.save(itr));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Itr")
  public void eliminar(Long id) {
    if (!itrRepository.existsById(id)) {
      throw new NotFoundException("ITR no encontrado");
    }
    itrRepository.deleteById(id);
  }
}
