package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.CategoriaRequestDto;
import uy.topcat.pd_backend.dto.CategoriaResponseDto;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.CategoriaMapper;
import uy.topcat.pd_backend.model.Categoria;
import uy.topcat.pd_backend.repository.CategoriaRepository;

@Service
@RequiredArgsConstructor
public class CategoriaService {

  private final CategoriaRepository categoriaRepository;

  private final CategoriaMapper categoriaMapper;

  @Auditable(operacion = Operacion.ALTA, entidad = "Categoria")
  public CategoriaResponseDto crear(CategoriaRequestDto dto) {
    Categoria categoria = categoriaMapper.toEntity(dto);

    return categoriaMapper.toResponse(categoriaRepository.save(categoria));
  }

  public List<CategoriaResponseDto> listar() {
    return categoriaMapper.toResponseList(categoriaRepository.findAll());
  }

  public CategoriaResponseDto buscarPorId(Long id) {
    Categoria categoria = categoriaRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Categoría no encontrada"));

    return categoriaMapper.toResponse(categoria);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Categoria")
  public CategoriaResponseDto actualizar(Long id, CategoriaRequestDto dto) {
    Categoria categoria = categoriaRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Categoría no encontrada"));

    categoriaMapper.updateEntity(dto, categoria);

    return categoriaMapper.toResponse(categoriaRepository.save(categoria));
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Categoria")
  public void eliminar(Long id) {
    if (!categoriaRepository.existsById(id)) {
      throw new NotFoundException("Categoría no encontrada");
    }

    categoriaRepository.deleteById(id);
  }
}
