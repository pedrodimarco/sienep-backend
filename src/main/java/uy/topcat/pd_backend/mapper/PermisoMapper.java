package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.PermisoRequestDto;
import uy.topcat.pd_backend.dto.PermisoResponseDto;
import uy.topcat.pd_backend.model.Permiso;

@Mapper(componentModel = "spring")
public interface PermisoMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "roles", ignore = true)
  Permiso toEntity(PermisoRequestDto dto);

  PermisoResponseDto toResponse(Permiso permiso);
  List<PermisoResponseDto> toResponseList(List<Permiso> permisos);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "roles", ignore = true)
  void updateEntity(PermisoRequestDto dto, @MappingTarget Permiso permiso);
}
