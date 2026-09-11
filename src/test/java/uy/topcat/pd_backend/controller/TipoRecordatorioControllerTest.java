package uy.topcat.pd_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uy.topcat.pd_backend.dto.TipoRecordatorioRequestDto;
import uy.topcat.pd_backend.dto.TipoRecordatorioResponseDto;
import uy.topcat.pd_backend.service.TipoRecordatorioService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TipoRecordatorioControllerTest {

    MockMvc mockMvc;

    ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    TipoRecordatorioService tipoRecordatorioService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TipoRecordatorioController(tipoRecordatorioService))
                .build();
    }

    private TipoRecordatorioResponseDto responseEjemplo() {
        TipoRecordatorioResponseDto response = new TipoRecordatorioResponseDto();
        response.setId(1L);
        response.setNombre("SEGUIMIENTO");
        return response;
    }

    @Test
    void crear_200() throws Exception {
        when(tipoRecordatorioService.crear(any(TipoRecordatorioRequestDto.class)))
                .thenReturn(responseEjemplo());

        mockMvc.perform(post("/api/tipo-recordatorio/v1")
                        .contentType("application/json")
                        .content("{\"nombre\": \"SEGUIMIENTO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.nombre").value("SEGUIMIENTO"));
    }

    @Test
    void crear_sinNombre_400() throws Exception {
        mockMvc.perform(post("/api/tipo-recordatorio/v1")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crear_nombreMuyLargo_400() throws Exception {
        mockMvc.perform(post("/api/tipo-recordatorio/v1")
                        .contentType("application/json")
                        .content("{\"nombre\": \"" + "X".repeat(31) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listar_200() throws Exception {
        when(tipoRecordatorioService.listar()).thenReturn(List.of(responseEjemplo()));

        mockMvc.perform(get("/api/tipo-recordatorio/v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("SEGUIMIENTO"));
    }

    @Test
    void buscarPorId_200() throws Exception {
        when(tipoRecordatorioService.buscarPorId(1L)).thenReturn(responseEjemplo());

        mockMvc.perform(get("/api/tipo-recordatorio/v1/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void actualizar_200() throws Exception {
        when(tipoRecordatorioService.actualizar(eq(1L), any(TipoRecordatorioRequestDto.class)))
                .thenReturn(responseEjemplo());

        mockMvc.perform(put("/api/tipo-recordatorio/v1/1")
                        .contentType("application/json")
                        .content("{\"nombre\": \"SEGUIMIENTO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void eliminar_200() throws Exception {
        mockMvc.perform(delete("/api/tipo-recordatorio/v1/1"))
                .andExpect(status().isOk());

        verify(tipoRecordatorioService).eliminar(1L);
    }
}
