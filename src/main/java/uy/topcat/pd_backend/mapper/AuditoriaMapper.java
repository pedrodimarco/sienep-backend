package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import uy.topcat.pd_backend.dto.AuditoriaResponseDto;
import uy.topcat.pd_backend.model.Auditoria;

@Mapper(componentModel = "spring")
public interface AuditoriaMapper {

  AuditoriaResponseDto toResponse(Auditoria auditoria);

  List<AuditoriaResponseDto> toResponseList(List<Auditoria> auditorias);
}
