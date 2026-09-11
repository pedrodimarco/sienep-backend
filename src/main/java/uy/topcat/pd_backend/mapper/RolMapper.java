package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.RolRequestDto;
import uy.topcat.pd_backend.dto.RolResponseDto;
import uy.topcat.pd_backend.model.Rol;

@Mapper(componentModel = "spring")
public interface RolMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  Rol toEntity(RolRequestDto dto);

  RolResponseDto toResponse(Rol rol);

  List<RolResponseDto> toResponseList(List<Rol> roles);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  void updateEntity(RolRequestDto dto, @MappingTarget Rol rol);
}
