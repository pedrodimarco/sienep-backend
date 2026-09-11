package uy.topcat.pd_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uy.topcat.pd_backend.dto.InstanciaRequestDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;
import uy.topcat.pd_backend.service.InstanciaService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class InstanciaControllerTest {

    MockMvc mockMvc;

    ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Mock
    InstanciaService instanciaService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new InstanciaController(instanciaService)).build();
    }

    @Test
    void crear_200() throws Exception {
        InstanciaRequestDto request = new InstanciaRequestDto();
        request.setCodigoInstancia(100L);
        request.setTitulo("Instancia Test");
        request.setDescripcion("Descripción");
        request.setComentarioConfidencial("Confidencial");
        request.setActiva(true);
        request.setIdEstudiante(1L);
        request.setFechaHora(LocalDateTime.of(2025, 3, 15, 14, 30));

        InstanciaResponseDto response = new InstanciaResponseDto();
        response.setId(1L);
        response.setTitulo("Instancia Test");
        response.setCodigoInstancia(100L);

        when(instanciaService.crear(any(InstanciaRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/instancia/v1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.titulo").value("Instancia Test"));
    }

    @Test
    void listarActivas_200() throws Exception {
        InstanciaResponseDto r1 = new InstanciaResponseDto();
        r1.setId(1L);
        r1.setTitulo("Instancia A");

        InstanciaResponseDto r2 = new InstanciaResponseDto();
        r2.setId(2L);
        r2.setTitulo("Instancia B");

        when(instanciaService.listarActivas()).thenReturn(List.of(r1, r2));

        mockMvc.perform(get("/api/instancia/v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[1].titulo").value("Instancia B"));
    }

    @Test
    void buscarPorId_200() throws Exception {
        InstanciaResponseDto response = new InstanciaResponseDto();
        response.setId(1L);
        response.setTitulo("Instancia Test");

        when(instanciaService.buscarPorId(1L)).thenReturn(response);

        mockMvc.perform(get("/api/instancia/v1/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.titulo").value("Instancia Test"));
    }

    @Test
    void eliminar_200() throws Exception {
        mockMvc.perform(delete("/api/instancia/v1/1"))
                .andExpect(status().isOk());
    }
}
