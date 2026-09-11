package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.TipoRecordatorioRequestDto;
import uy.topcat.pd_backend.dto.TipoRecordatorioResponseDto;
import uy.topcat.pd_backend.model.TipoRecordatorio;

@Mapper(componentModel = "spring")
public interface TipoRecordatorioMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  TipoRecordatorio toEntity(TipoRecordatorioRequestDto dto);

  TipoRecordatorioResponseDto toResponse(TipoRecordatorio tipoRecordatorio);

  List<TipoRecordatorioResponseDto> toResponseList(List<TipoRecordatorio> tiposRecordatorio);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  void updateEntity(TipoRecordatorioRequestDto dto, @MappingTarget TipoRecordatorio tipoRecordatorio);
}
