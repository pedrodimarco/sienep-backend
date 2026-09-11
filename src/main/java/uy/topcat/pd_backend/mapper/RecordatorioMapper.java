package uy.topcat.pd_backend.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.RecordatorioRequestDto;
import uy.topcat.pd_backend.dto.RecordatorioResponseDto;
import uy.topcat.pd_backend.model.Instancia;
import uy.topcat.pd_backend.model.Recordatorio;
import uy.topcat.pd_backend.model.TipoRecordatorio;

@Mapper(componentModel = "spring")
public interface RecordatorioMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  @Mapping(source = "idInstancia", target = "instancia")
  @Mapping(source = "idTipoRecordatorio", target = "tipo")
  Recordatorio toEntity(RecordatorioRequestDto dto);

  @Mapping(source = "instancia.id", target = "idInstancia")
  @Mapping(source = "tipo.id", target = "idTipoRecordatorio")
  RecordatorioResponseDto toResponse(Recordatorio recordatorio);

  List<RecordatorioResponseDto> toResponseList(List<Recordatorio> recordatorios);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "activo", ignore = true)
  @Mapping(target = "fechaCreacion", ignore = true)
  @Mapping(target = "fechaModificacion", ignore = true)
  @Mapping(source = "idInstancia", target = "instancia")
  @Mapping(source = "idTipoRecordatorio", target = "tipo")
  void updateEntity(RecordatorioRequestDto dto, @MappingTarget Recordatorio recordatorio);

  default Instancia instanciaFromId(Long id) {
    if (id == null) {
      return null;
    }
    Instancia instancia = new Instancia();
    instancia.setId(id);
    return instancia;
  }

  default TipoRecordatorio tipoRecordatorioFromId(Long id) {
    if (id == null) {
      return null;
    }
    TipoRecordatorio tipoRecordatorio = new TipoRecordatorio();
    tipoRecordatorio.setId(id);
    return tipoRecordatorio;
  }
}
