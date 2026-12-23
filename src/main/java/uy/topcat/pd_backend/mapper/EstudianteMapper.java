package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;
import uy.topcat.pd_backend.dto.EstudianteDto;
import uy.topcat.pd_backend.dto.EstudianteResponseDto;
import uy.topcat.pd_backend.dto.EstudianteUpdateDto;
import uy.topcat.pd_backend.model.Estudiante;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE,
    builder = @Builder(disableBuilder = true))
public interface EstudianteMapper {

  Estudiante toEntity(EstudianteDto dto);

  EstudianteResponseDto toResponse(Estudiante estudiante);

  List<EstudianteResponseDto> toResponseList(List<Estudiante> estudiantes);

  @Mapping(target = "password", ignore = true)
  @Mapping(target = "versionCredenciales", ignore = true)
  void updateEntity(EstudianteUpdateDto dto, @MappingTarget Estudiante estudiante);
}
