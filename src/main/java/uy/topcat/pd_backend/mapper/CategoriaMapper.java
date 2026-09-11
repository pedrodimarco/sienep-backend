package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.CategoriaRequestDto;
import uy.topcat.pd_backend.dto.CategoriaResponseDto;
import uy.topcat.pd_backend.model.Categoria;

@Mapper(componentModel = "spring")
public interface CategoriaMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  Categoria toEntity(CategoriaRequestDto dto);

  CategoriaResponseDto toResponse(Categoria categoria);

  List<CategoriaResponseDto> toResponseList(List<Categoria> categorias);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  void updateEntity(CategoriaRequestDto dto, @MappingTarget Categoria categoria);
}
