package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.ItrRequestDto;
import uy.topcat.pd_backend.dto.ItrResponseDto;
import uy.topcat.pd_backend.model.Itr;

@Mapper(componentModel = "spring")
public interface ItrMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "carreras", ignore = true)
  Itr toEntity(ItrRequestDto dto);

  ItrResponseDto toResponse(Itr itr);
  List<ItrResponseDto> toResponseList(List<Itr> itrs);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "carreras", ignore = true)
  void updateEntity(ItrRequestDto dto, @MappingTarget Itr itr);
}
