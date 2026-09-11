package uy.topcat.pd_backend.mapper;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import uy.topcat.pd_backend.dto.InstanciaFichaDto;
import uy.topcat.pd_backend.dto.InstanciaRequestDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;
import uy.topcat.pd_backend.model.Incidencia;
import uy.topcat.pd_backend.model.Instancia;
import uy.topcat.pd_backend.model.InstanciaComun;

import java.util.List;

@Mapper(componentModel = "spring")
public interface InstanciaMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estudiante", ignore = true)
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaModificacion", ignore = true)
    Instancia toEntity(InstanciaRequestDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estudiante", ignore = true)
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaModificacion", ignore = true)
    Instancia toEntity(InstanciaFichaDto dto);

    InstanciaResponseDto toResponse(Instancia instancia);
    List<InstanciaResponseDto> toResponseList(List<Instancia> instancias);

    /** Completa tipo y lugar según el subtipo concreto de la instancia (herencia JOINED). */
    @AfterMapping
    default void completarTipo(Instancia instancia, @MappingTarget InstanciaResponseDto dto) {
        if (instancia instanceof Incidencia incidencia) {
            dto.setTipo("INCIDENCIA");
            dto.setLugar(incidencia.getLugar());
        } else if (instancia instanceof InstanciaComun) {
            dto.setTipo("COMUN");
        } else {
            dto.setTipo("INSTANCIA");
        }
    }

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estudiante", ignore = true)
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaModificacion", ignore = true)
    void updateEntity(InstanciaRequestDto dto, @MappingTarget Instancia instancia);
}
