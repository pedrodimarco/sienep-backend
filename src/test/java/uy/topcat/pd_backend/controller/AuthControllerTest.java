package uy.topcat.pd_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uy.topcat.pd_backend.dto.LoginRequestDto;
import uy.topcat.pd_backend.dto.LoginResponseDto;
import org.springframework.security.authentication.BadCredentialsException;
import uy.topcat.pd_backend.exception.GlobalExceptionHandler;
import uy.topcat.pd_backend.service.AuthService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    MockMvc mockMvc;

    ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    AuthService authService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void login_200() throws Exception {
        LoginRequestDto request = new LoginRequestDto();
        request.setEmail("test@test.com");
        request.setPassword("password123");

        LoginResponseDto response = new LoginResponseDto("token.mock", "Test User");

        when(authService.login(any(LoginRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/v1/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token.mock"))
                .andExpect(jsonPath("$.nombre").value("Test User"));
    }

    @Test
    void logout_200_revocaElTokenDelHeader() throws Exception {
        mockMvc.perform(post("/api/auth/v1/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token.mock"))
                .andExpect(status().isOk())
                .andExpect(content().string("Sesión cerrada correctamente."));

        verify(authService).logout("token.mock");
    }

    @Test
    void logout_sinHeader_401() throws Exception {
        doThrow(new BadCredentialsException("No se recibió el token de sesión."))
                .when(authService).logout(null);

        mockMvc.perform(post("/api/auth/v1/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales inválidas."));
    }
}
