package uy.topcat.pd_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uy.topcat.pd_backend.dto.ArchivoRequestDto;
import uy.topcat.pd_backend.dto.ArchivoResponseDto;
import uy.topcat.pd_backend.service.ArchivoService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ArchivoControllerTest {

    MockMvc mockMvc;

    ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    ArchivoService archivoService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ArchivoController(archivoService)).build();
    }

    private ArchivoRequestDto requestValido() {
        ArchivoRequestDto request = new ArchivoRequestDto();
        request.setNombre("informe-medico.pdf");
        request.setFormato("pdf");
        request.setUrlArchivo("https://bucket.s3.amazonaws.com/informe-medico.pdf");
        request.setTamanio("1.5 MB");
        request.setIdEstudiante(1L);
        return request;
    }

    private ArchivoResponseDto responseEjemplo() {
        ArchivoResponseDto response = new ArchivoResponseDto();
        response.setId(1L);
        response.setNombre("informe-medico.pdf");
        response.setIdEstudiante(1L);
        return response;
    }

    @Test
    void crear_200() throws Exception {
        when(archivoService.crear(any(ArchivoRequestDto.class))).thenReturn(responseEjemplo());

        mockMvc.perform(post("/api/archivo/v1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(requestValido())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.nombre").value("informe-medico.pdf"))
                .andExpect(jsonPath("$.idEstudiante").value(1L));
    }

    @Test
    void crear_sinNombre_400() throws Exception {
        ArchivoRequestDto request = requestValido();
        request.setNombre(null);

        mockMvc.perform(post("/api/archivo/v1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crear_sinEstudiante_400() throws Exception {
        ArchivoRequestDto request = requestValido();
        request.setIdEstudiante(null);

        mockMvc.perform(post("/api/archivo/v1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listar_200() throws Exception {
        when(archivoService.listar()).thenReturn(List.of(responseEjemplo()));

        mockMvc.perform(get("/api/archivo/v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("informe-medico.pdf"));
    }

    @Test
    void buscarPorId_200() throws Exception {
        when(archivoService.buscarPorId(1L)).thenReturn(responseEjemplo());

        mockMvc.perform(get("/api/archivo/v1/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void listarPorEstudiante_200() throws Exception {
        when(archivoService.listarPorEstudiante(1L)).thenReturn(List.of(responseEjemplo()));

        mockMvc.perform(get("/api/archivo/v1/estudiante/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idEstudiante").value(1L));
    }

    @Test
    void actualizar_200() throws Exception {
        when(archivoService.actualizar(eq(1L), any(ArchivoRequestDto.class))).thenReturn(responseEjemplo());

        mockMvc.perform(put("/api/archivo/v1/1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(requestValido())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void eliminar_200() throws Exception {
        mockMvc.perform(delete("/api/archivo/v1/1"))
                .andExpect(status().isOk());

        verify(archivoService).eliminar(1L);
    }
}
