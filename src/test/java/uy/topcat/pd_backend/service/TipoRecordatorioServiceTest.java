package uy.topcat.pd_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uy.topcat.pd_backend.dto.TipoRecordatorioRequestDto;
import uy.topcat.pd_backend.dto.TipoRecordatorioResponseDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.TipoRecordatorioMapper;
import uy.topcat.pd_backend.model.TipoRecordatorio;
import uy.topcat.pd_backend.repository.RecordatorioRepository;
import uy.topcat.pd_backend.repository.TipoRecordatorioRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TipoRecordatorioServiceTest {

    @Mock
    private TipoRecordatorioRepository tipoRecordatorioRepository;

    @Mock
    private RecordatorioRepository recordatorioRepository;

    @Mock
    private TipoRecordatorioMapper tipoRecordatorioMapper;

    @InjectMocks
    private TipoRecordatorioService tipoRecordatorioService;

    private TipoRecordatorioRequestDto nuevoDto(String nombre) {
        TipoRecordatorioRequestDto dto = new TipoRecordatorioRequestDto();
        dto.setNombre(nombre);
        return dto;
    }

    @Test
    void crear_nombreDuplicado_lanzaBusinessException() {
        when(tipoRecordatorioRepository.existsByNombreIgnoreCase("SEGUIMIENTO")).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> tipoRecordatorioService.crear(nuevoDto("SEGUIMIENTO")));
        verify(tipoRecordatorioRepository, never()).save(any());
    }

    @Test
    void crear_ok_devuelveResponse() {
        TipoRecordatorioRequestDto dto = nuevoDto("MEDICO");
        TipoRecordatorio entidad = new TipoRecordatorio();
        TipoRecordatorioResponseDto response = new TipoRecordatorioResponseDto();

        when(tipoRecordatorioRepository.existsByNombreIgnoreCase("MEDICO")).thenReturn(false);
        when(tipoRecordatorioMapper.toEntity(dto)).thenReturn(entidad);
        when(tipoRecordatorioRepository.save(entidad)).thenReturn(entidad);
        when(tipoRecordatorioMapper.toResponse(entidad)).thenReturn(response);

        TipoRecordatorioResponseDto resultado = tipoRecordatorioService.crear(dto);

        assertSame(response, resultado);
        verify(tipoRecordatorioRepository).save(entidad);
    }

    @Test
    void listar_devuelveLista() {
        when(tipoRecordatorioRepository.findAll())
                .thenReturn(List.of(new TipoRecordatorio(), new TipoRecordatorio()));
        when(tipoRecordatorioMapper.toResponseList(any()))
                .thenReturn(List.of(new TipoRecordatorioResponseDto(), new TipoRecordatorioResponseDto()));

        assertEquals(2, tipoRecordatorioService.listar().size());
    }

    @Test
    void buscarPorId_inexistente_lanzaNotFound() {
        when(tipoRecordatorioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> tipoRecordatorioService.buscarPorId(99L));
    }

    @Test
    void actualizar_inexistente_lanzaNotFound() {
        when(tipoRecordatorioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> tipoRecordatorioService.actualizar(99L, nuevoDto("MEDICO")));
    }

    @Test
    void actualizar_nombreDeOtroTipo_lanzaBusinessException() {
        when(tipoRecordatorioRepository.findById(1L)).thenReturn(Optional.of(new TipoRecordatorio()));
        when(tipoRecordatorioRepository.existsByNombreIgnoreCaseAndIdNot("ENTREVISTA", 1L)).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> tipoRecordatorioService.actualizar(1L, nuevoDto("ENTREVISTA")));
        verify(tipoRecordatorioRepository, never()).save(any());
    }

    @Test
    void actualizar_ok_devuelveResponse() {
        TipoRecordatorioRequestDto dto = nuevoDto("MEDICO");
        TipoRecordatorio entidad = new TipoRecordatorio();
        TipoRecordatorioResponseDto response = new TipoRecordatorioResponseDto();

        when(tipoRecordatorioRepository.findById(1L)).thenReturn(Optional.of(entidad));
        when(tipoRecordatorioRepository.existsByNombreIgnoreCaseAndIdNot("MEDICO", 1L)).thenReturn(false);
        when(tipoRecordatorioRepository.save(entidad)).thenReturn(entidad);
        when(tipoRecordatorioMapper.toResponse(entidad)).thenReturn(response);

        TipoRecordatorioResponseDto resultado = tipoRecordatorioService.actualizar(1L, dto);

        assertSame(response, resultado);
        verify(tipoRecordatorioMapper).updateEntity(dto, entidad);
        verify(tipoRecordatorioRepository).save(entidad);
    }

    @Test
    void eliminar_inexistente_lanzaNotFound() {
        when(tipoRecordatorioRepository.existsById(99L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> tipoRecordatorioService.eliminar(99L));
    }

    @Test
    void eliminar_conRecordatoriosAsociados_lanzaBusinessException() {
        when(tipoRecordatorioRepository.existsById(1L)).thenReturn(true);
        when(recordatorioRepository.existsByTipoId(1L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> tipoRecordatorioService.eliminar(1L));
        verify(tipoRecordatorioRepository, never()).deleteById(any());
    }

    @Test
    void eliminar_ok_borraElTipo() {
        when(tipoRecordatorioRepository.existsById(1L)).thenReturn(true);
        when(recordatorioRepository.existsByTipoId(1L)).thenReturn(false);

        tipoRecordatorioService.eliminar(1L);

        verify(tipoRecordatorioRepository).deleteById(1L);
    }
}
