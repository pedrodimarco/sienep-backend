package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.ArchivoRequestDto;
import uy.topcat.pd_backend.dto.ArchivoResponseDto;
import uy.topcat.pd_backend.model.Archivo;
import uy.topcat.pd_backend.model.Estudiante;

@Mapper(componentModel = "spring")
public interface ArchivoMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(source = "idEstudiante", target = "estudiante")
  Archivo toEntity(ArchivoRequestDto dto);

  @Mapping(source = "estudiante.id", target = "idEstudiante")
  ArchivoResponseDto toResponse(Archivo archivo);

  List<ArchivoResponseDto> toResponseList(List<Archivo> archivos);

  @Mapping(target = "id", ignore = true)
  @Mapping(source = "idEstudiante", target = "estudiante")
  void updateEntity(ArchivoRequestDto dto, @MappingTarget Archivo archivo);

  default Estudiante estudianteFromId(Long id) {
    if (id == null) {
      return null;
    }
    Estudiante estudiante = new Estudiante();
    estudiante.setId(id);
    return estudiante;
  }
}
