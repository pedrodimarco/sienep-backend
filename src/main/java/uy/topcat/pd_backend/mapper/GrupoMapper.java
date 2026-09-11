package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.GrupoRequestDto;
import uy.topcat.pd_backend.dto.GrupoResponseDto;
import uy.topcat.pd_backend.model.Carrera;
import uy.topcat.pd_backend.model.Grupo;

@Mapper(componentModel = "spring")
public interface GrupoMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  @Mapping(source = "idCarrera", target = "carrera")
  Grupo toEntity(GrupoRequestDto dto);

  @Mapping(source = "carrera.id", target = "idCarrera")
  GrupoResponseDto toResponse(Grupo grupo);

  List<GrupoResponseDto> toResponseList(List<Grupo> grupos);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  @Mapping(source = "idCarrera", target = "carrera")
  void updateEntity(GrupoRequestDto dto, @MappingTarget Grupo grupo);

  default Carrera carreraFromId(Long id) {
    if (id == null) {
      return null;
    }
    Carrera carrera = new Carrera();
    carrera.setId(id);
    return carrera;
  }
}
