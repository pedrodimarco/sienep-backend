package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.InvolucradoRequestDto;
import uy.topcat.pd_backend.dto.InvolucradoResponseDto;
import uy.topcat.pd_backend.model.Incidencia;
import uy.topcat.pd_backend.model.Involucrado;

@Mapper(componentModel = "spring")
public interface InvolucradoMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(source = "idIncidencia", target = "incidencia")
  Involucrado toEntity(InvolucradoRequestDto dto);

  @Mapping(source = "incidencia.id", target = "idIncidencia")
  InvolucradoResponseDto toResponse(Involucrado involucrado);

  List<InvolucradoResponseDto> toResponseList(List<Involucrado> involucrados);

  @Mapping(target = "id", ignore = true)
  @Mapping(source = "idIncidencia", target = "incidencia")
  void updateEntity(InvolucradoRequestDto dto, @MappingTarget Involucrado involucrado);

  default Incidencia incidenciaFromId(Long id) {
    if (id == null) {
      return null;
    }
    Incidencia incidencia = new Incidencia();
    incidencia.setId(id);
    return incidencia;
  }
}
