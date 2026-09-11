package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.CarreraRequestDto;
import uy.topcat.pd_backend.dto.CarreraResponseDto;
import uy.topcat.pd_backend.model.Carrera;

@Mapper(componentModel = "spring")
public interface CarreraMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  Carrera toEntity(CarreraRequestDto dto);

  CarreraResponseDto toResponse(Carrera carrera);

  List<CarreraResponseDto> toResponseList(List<Carrera> carreras);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  void updateEntity(CarreraRequestDto dto, @MappingTarget Carrera carrera);
}
