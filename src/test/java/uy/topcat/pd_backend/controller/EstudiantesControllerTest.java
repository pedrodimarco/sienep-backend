package uy.topcat.pd_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uy.topcat.pd_backend.dto.EstudianteDto;
import uy.topcat.pd_backend.dto.EstudianteResponseDto;
import uy.topcat.pd_backend.dto.EstudianteUpdateDto;
import uy.topcat.pd_backend.exception.GlobalExceptionHandler;
import uy.topcat.pd_backend.service.EstudianteService;
import uy.topcat.pd_backend.service.InstanciaService;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class EstudiantesControllerTest {

    MockMvc mockMvc;

    ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Mock
    EstudianteService estudianteService;

    @Mock
    InstanciaService instanciaService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new EstudiantesController(estudianteService, instanciaService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void crearEstudiante_200() throws Exception {
        EstudianteDto request = new EstudianteDto();
        request.setNombre("Juan");
        request.setApellido("Perez");
        request.setEmail("juan@test.com");
        request.setCedula("11111111");
        request.setPassword("password123");
        request.setFechaNacimiento(LocalDate.of(2000, 1, 1));

        EstudianteResponseDto response = new EstudianteResponseDto();
        response.setId(1L);
        response.setNombre("Juan");
        response.setApellido("Perez");
        response.setEmail("juan@test.com");
        response.setCedula("12345678");

        when(estudianteService.crear(any(EstudianteDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/estudiante/v1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.nombre").value("Juan"))
                .andExpect(jsonPath("$.email").value("juan@test.com"));
    }

    @Test
    void listarActivos_200() throws Exception {
        EstudianteResponseDto r1 = new EstudianteResponseDto();
        r1.setId(1L);
        r1.setNombre("Juan");

        EstudianteResponseDto r2 = new EstudianteResponseDto();
        r2.setId(2L);
        r2.setNombre("Maria");

        when(estudianteService.listarActivos()).thenReturn(List.of(r1, r2));

        mockMvc.perform(get("/api/estudiante/v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[1].nombre").value("Maria"));
    }

    @Test
    void buscarPorId_200() throws Exception {
        EstudianteResponseDto response = new EstudianteResponseDto();
        response.setId(1L);
        response.setNombre("Juan");

        when(estudianteService.buscarPorId(1L)).thenReturn(response);

        mockMvc.perform(get("/api/estudiante/v1/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.nombre").value("Juan"));
    }

    @Test
    void crearEstudiante_soloDigitos_200() throws Exception {
        EstudianteDto request = new EstudianteDto();
        request.setNombre("Juan");
        request.setApellido("Perez");
        request.setEmail("juan@test.com");
        request.setCedula("12345672");
        request.setPassword("password123");
        request.setFechaNacimiento(LocalDate.of(2000, 1, 1));

        EstudianteResponseDto response = new EstudianteResponseDto();
        response.setId(1L);
        response.setNombre("Juan");
        response.setApellido("Perez");
        response.setEmail("juan@test.com");
        response.setCedula("12345672");

        when(estudianteService.crear(any(EstudianteDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/estudiante/v1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cedula").value("12345672"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"abc", "12345", "12345678", "1.234.567-2", "1234567-2"})
    void crearEstudiante_cedulaInvalida_400(String cedula) throws Exception {
        EstudianteDto request = new EstudianteDto();
        request.setNombre("Juan");
        request.setApellido("Perez");
        request.setEmail("juan@test.com");
        request.setCedula(cedula);
        request.setPassword("password123");
        request.setFechaNacimiento(LocalDate.of(2000, 1, 1));

        mockMvc.perform(post("/api/estudiante/v1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'cedula')]").exists());
    }

    @Test
    void actualizarEstudiante_sinPassword_200() throws Exception {
        EstudianteUpdateDto request = new EstudianteUpdateDto();
        request.setNombre("Juan");
        request.setApellido("Perez");
        request.setEmail("juan.actualizado@test.com");
        request.setFechaNacimiento(LocalDate.of(2000, 1, 1));

        EstudianteResponseDto response = new EstudianteResponseDto();
        response.setId(1L);
        response.setNombre("Juan");
        response.setApellido("Perez");
        response.setEmail("juan.actualizado@test.com");

        when(estudianteService.actualizar(eq(1L), any(EstudianteUpdateDto.class))).thenReturn(response);

        mockMvc.perform(put("/api/estudiante/v1/1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.email").value("juan.actualizado@test.com"));
    }

    @Test
    void actualizarEstudiante_emailInvalido_400() throws Exception {
        EstudianteUpdateDto request = new EstudianteUpdateDto();
        request.setNombre("Juan");
        request.setApellido("Perez");
        request.setEmail("no-es-un-email");
        request.setFechaNacimiento(LocalDate.of(2000, 1, 1));

        mockMvc.perform(put("/api/estudiante/v1/1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'email')]").exists());
    }

    @Test
    void bajaEstudiante_200() throws Exception {
        mockMvc.perform(delete("/api/estudiante/v1/1"))
                .andExpect(status().isOk());
    }
}
