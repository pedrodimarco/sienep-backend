package uy.topcat.pd_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uy.topcat.pd_backend.dto.InstanciaFichaDto;
import uy.topcat.pd_backend.dto.InstanciaRequestDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.InstanciaMapper;
import uy.topcat.pd_backend.model.Estudiante;
import uy.topcat.pd_backend.model.Instancia;
import uy.topcat.pd_backend.repository.EstudianteRepository;
import uy.topcat.pd_backend.repository.InstanciaRepository;
import uy.topcat.pd_backend.security.ControlAccesoSensible;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InstanciaServiceTest {

    @Mock
    private InstanciaRepository instanciaRepository;

    @Mock
    private EstudianteRepository estudianteRepository;

    @Mock
    private InstanciaMapper instanciaMapper;

    @Mock
    private NotificacionService notificacionService;

    @Mock
    private CalendarService calendarService;

    @Mock
    private ControlAccesoSensible controlAccesoSensible;

    @InjectMocks
    private InstanciaService instanciaService;

    private void aplicarDevuelveElMismo() {
        when(controlAccesoSensible.aplicar(any(InstanciaResponseDto.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    private Estudiante estudiante() {
        Estudiante estudiante = new Estudiante();
        estudiante.setEmail("ana@example.com");
        return estudiante;
    }

    private InstanciaRequestDto requestDto() {
        InstanciaRequestDto dto = new InstanciaRequestDto();
        dto.setIdEstudiante(1L);
        dto.setTitulo("Tutoría");
        return dto;
    }

    @Test
    void crear_estudianteInexistente_lanzaNotFound() {
        when(estudianteRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> instanciaService.crear(requestDto()));
        verify(instanciaRepository, never()).save(any());
        verify(notificacionService, never()).notificarCreacionInstancia(any(), any(), any());
    }

    @Test
    void crear_ok_guardaAsociaEstudianteNotificaYGeneraEvento() {
        InstanciaRequestDto dto = requestDto();
        Estudiante estudiante = estudiante();
        Instancia instancia = new Instancia();
        instancia.setTitulo("Tutoría");
        InstanciaResponseDto response = new InstanciaResponseDto();

        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(estudiante));
        when(instanciaMapper.toEntity(dto)).thenReturn(instancia);
        when(instanciaRepository.save(instancia)).thenReturn(instancia);
        when(instanciaMapper.toResponse(instancia)).thenReturn(response);
        aplicarDevuelveElMismo();

        InstanciaResponseDto resultado = instanciaService.crear(dto);

        assertSame(response, resultado);
        assertSame(estudiante, instancia.getEstudiante());
        verify(instanciaRepository).save(instancia);
        verify(notificacionService).notificarCreacionInstancia(eq("ana@example.com"), any(), eq("Tutoría"));
        verify(calendarService).crearEvento(any());
    }

    @Test
    void crearDesdeEstudiante_estudianteInexistente_lanzaNotFound() {
        InstanciaFichaDto dto = new InstanciaFichaDto();
        when(estudianteRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> instanciaService.crearDesdeEstudiante(5L, dto));
        verify(instanciaRepository, never()).save(any());
    }

    @Test
    void crearDesdeEstudiante_ok_tomaEstudianteDelPathYNotifica() {
        InstanciaFichaDto dto = new InstanciaFichaDto();
        dto.setTitulo("Seguimiento");
        Estudiante estudiante = estudiante();
        Instancia instancia = new Instancia();
        instancia.setTitulo("Seguimiento");
        InstanciaResponseDto response = new InstanciaResponseDto();

        when(estudianteRepository.findById(5L)).thenReturn(Optional.of(estudiante));
        when(instanciaMapper.toEntity(dto)).thenReturn(instancia);
        when(instanciaRepository.save(instancia)).thenReturn(instancia);
        when(instanciaMapper.toResponse(instancia)).thenReturn(response);
        aplicarDevuelveElMismo();

        InstanciaResponseDto resultado = instanciaService.crearDesdeEstudiante(5L, dto);

        assertSame(response, resultado);
        assertSame(estudiante, instancia.getEstudiante());
        verify(notificacionService).notificarCreacionInstancia(eq("ana@example.com"), any(), eq("Seguimiento"));
        verify(calendarService).crearEvento(any());
    }

    @Test
    void listarActivas_devuelveLista() {
        InstanciaResponseDto r1 = new InstanciaResponseDto();
        InstanciaResponseDto r2 = new InstanciaResponseDto();

        when(instanciaRepository.findAllByActivaTrue()).thenReturn(List.of(new Instancia(), new Instancia()));
        when(instanciaMapper.toResponseList(any())).thenReturn(List.of(r1, r2));

        List<InstanciaResponseDto> resultado = instanciaService.listarActivas();

        assertEquals(2, resultado.size());
        verify(controlAccesoSensible, times(2)).aplicar(any(InstanciaResponseDto.class));
    }

    @Test
    void listarPorEstudiante_devuelveLista() {
        when(instanciaRepository.findAllByEstudianteId(1L)).thenReturn(List.of(new Instancia()));
        when(instanciaMapper.toResponseList(any())).thenReturn(List.of(new InstanciaResponseDto()));

        List<InstanciaResponseDto> resultado = instanciaService.listarPorEstudiante(1L);

        assertEquals(1, resultado.size());
    }

    @Test
    void buscarPorId_existente_aplicaControlAcceso() {
        Instancia entity = new Instancia();
        InstanciaResponseDto response = new InstanciaResponseDto();

        when(instanciaRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(instanciaMapper.toResponse(entity)).thenReturn(response);
        aplicarDevuelveElMismo();

        InstanciaResponseDto resultado = instanciaService.buscarPorId(1L);

        assertSame(response, resultado);
        verify(controlAccesoSensible).aplicar(response);
    }

    @Test
    void buscarPorId_inexistente_lanzaNotFound() {
        when(instanciaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> instanciaService.buscarPorId(99L));
    }

    @Test
    void actualizar_ok_asociaEstudianteYGeneraEvento() {
        InstanciaRequestDto dto = requestDto();
        Estudiante estudiante = estudiante();
        Instancia existing = new Instancia();
        Instancia saved = new Instancia();
        saved.setTitulo("Tutoría");
        InstanciaResponseDto response = new InstanciaResponseDto();

        when(instanciaRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(estudiante));
        when(instanciaRepository.save(existing)).thenReturn(saved);
        when(instanciaMapper.toResponse(saved)).thenReturn(response);
        aplicarDevuelveElMismo();

        InstanciaResponseDto resultado = instanciaService.actualizar(1L, dto);

        assertSame(response, resultado);
        assertSame(estudiante, existing.getEstudiante());
        verify(instanciaMapper).updateEntity(dto, existing);
        verify(calendarService).crearEvento(any());
    }

    @Test
    void eliminar_inexistente_lanzaNotFound() {
        when(instanciaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> instanciaService.eliminar(99L));
        verify(instanciaRepository, never()).save(any());
    }

    @Test
    void eliminar_ok_marcaInactiva() {
        Instancia instancia = new Instancia();
        instancia.setActiva(true);
        when(instanciaRepository.findById(1L)).thenReturn(Optional.of(instancia));

        instanciaService.eliminar(1L);

        assertFalse(instancia.getActiva(), "la baja lógica debe dejar la instancia inactiva");
        verify(instanciaRepository).save(instancia);
        verify(calendarService).crearEvento(any());
    }
}
