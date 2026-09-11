package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.TelefonoRequestDto;
import uy.topcat.pd_backend.dto.TelefonoResponseDto;
import uy.topcat.pd_backend.model.Estudiante;
import uy.topcat.pd_backend.model.Telefono;

@Mapper(componentModel = "spring")
public interface TelefonoMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  @Mapping(source = "idEstudiante", target = "estudiante")
  Telefono toEntity(TelefonoRequestDto dto);

  @Mapping(source = "estudiante.id", target = "idEstudiante")
  TelefonoResponseDto toResponse(Telefono telefono);

  List<TelefonoResponseDto> toResponseList(List<Telefono> telefonos);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  @Mapping(source = "idEstudiante", target = "estudiante")
  void updateEntity(TelefonoRequestDto dto, @MappingTarget Telefono telefono);

  default Estudiante estudianteFromId(Long id) {
    if (id == null) {
      return null;
    }
    Estudiante estudiante = new Estudiante();
    estudiante.setId(id);
    return estudiante;
  }
}
