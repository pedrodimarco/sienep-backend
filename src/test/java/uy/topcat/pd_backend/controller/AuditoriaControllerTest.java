package uy.topcat.pd_backend.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uy.topcat.pd_backend.dto.AuditoriaFiltroDto;
import uy.topcat.pd_backend.dto.AuditoriaResponseDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.GlobalExceptionHandler;
import uy.topcat.pd_backend.service.AuditoriaService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuditoriaControllerTest {

    MockMvc mockMvc;

    @Mock
    AuditoriaService auditoriaService;

    @Captor
    ArgumentCaptor<AuditoriaFiltroDto> filtroCaptor;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuditoriaController(auditoriaService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void listar_sinFiltros_200() throws Exception {
        AuditoriaResponseDto registro = AuditoriaResponseDto.builder()
                .id(1L)
                .usuarioEmail("admin@example.com")
                .operacion("LOGIN")
                .entidad("Usuario")
                .fechaHora(LocalDateTime.of(2026, 7, 15, 14, 30))
                .exitoso(true)
                .build();

        when(auditoriaService.listar(any(AuditoriaFiltroDto.class))).thenReturn(List.of(registro));

        mockMvc.perform(get("/api/auditoria/v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].usuarioEmail").value("admin@example.com"))
                .andExpect(jsonPath("$[0].operacion").value("LOGIN"))
                .andExpect(jsonPath("$[0].exitoso").value(true));
    }

    @Test
    void listar_conFechas_pasaElPeriodoAlServicio() throws Exception {
        when(auditoriaService.listar(any(AuditoriaFiltroDto.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/auditoria/v1")
                        .param("fechaInicio", "2026-07-01")
                        .param("fechaFin", "2026-07-31"))
                .andExpect(status().isOk());

        verify(auditoriaService).listar(filtroCaptor.capture());
        assertEquals(LocalDate.of(2026, 7, 1), filtroCaptor.getValue().getFechaInicio());
        assertEquals(LocalDate.of(2026, 7, 31), filtroCaptor.getValue().getFechaFin());
    }

    @Test
    void listar_fechaConFormatoInvalido_400() throws Exception {
        mockMvc.perform(get("/api/auditoria/v1").param("fechaInicio", "01/07/2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("fechaInicio"))
                .andExpect(jsonPath("$.fieldErrors[0].message")
                        .value("El valor no es una fecha válida (formato esperado: aaaa-MM-dd)"));

        verify(auditoriaService, never()).listar(any());
    }

    @Test
    void listar_fechaInexistente_400() throws Exception {
        mockMvc.perform(get("/api/auditoria/v1").param("fechaFin", "2026-02-31"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("fechaFin"));

        verify(auditoriaService, never()).listar(any());
    }

    @Test
    void listar_periodoRechazadoPorElServicio_400() throws Exception {
        when(auditoriaService.listar(any(AuditoriaFiltroDto.class)))
                .thenThrow(new BusinessException("La fecha de inicio no puede ser posterior a la fecha actual."));

        mockMvc.perform(get("/api/auditoria/v1").param("fechaInicio", "2099-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("La fecha de inicio no puede ser posterior a la fecha actual."));
    }
}
