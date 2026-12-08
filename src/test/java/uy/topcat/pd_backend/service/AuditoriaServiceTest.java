package uy.topcat.pd_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.fasterxml.jackson.databind.ObjectMapper;
import uy.topcat.pd_backend.dto.AuditoriaFiltroDto;
import uy.topcat.pd_backend.dto.AuditoriaResponseDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.mapper.AuditoriaMapper;
import uy.topcat.pd_backend.model.Auditoria;
import uy.topcat.pd_backend.repository.AuditoriaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

    @Mock
    private AuditoriaRepository auditoriaRepository;

    @Mock
    private AuditoriaMapper auditoriaMapper;

    @InjectMocks
    private AuditoriaService auditoriaService;

    @Captor
    private ArgumentCaptor<Auditoria> auditoriaCaptor;

    @AfterEach
    void limpiarPeticion() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void loginExitoso_guardaIdentidadValidada_yDireccionRemotaSinConfiarEnHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.10");
        request.addHeader("X-Forwarded-For", "203.0.113.99");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        auditoriaService.registrarLoginExitoso(42L, "ana@example.com");

        verify(auditoriaRepository).save(auditoriaCaptor.capture());
        Auditoria row = auditoriaCaptor.getValue();
        assertEquals("ana@example.com", row.getUsuarioEmail());
        assertEquals(42L, row.getIdEntidad());
        assertEquals("LOGIN", row.getOperacion());
        assertEquals("Usuario", row.getEntidad());
        assertTrue(row.getExitoso());
        assertNotNull(row.getFechaHora());
        assertEquals("192.0.2.10", row.getDireccionIp());
        assertEquals("{}", row.getDetalle());
    }

    @Test
    void loginFallido_guardaIntentoSinIdentidadAutenticada_yEscapaElDetalle() throws Exception {
        String email = "intento\"\n@example.invalid";
        auditoriaService.registrarLoginFallido(email);

        verify(auditoriaRepository).save(auditoriaCaptor.capture());
        Auditoria row = auditoriaCaptor.getValue();
        assertEquals("ANÓNIMO", row.getUsuarioEmail());
        assertNull(row.getIdEntidad());
        assertFalse(row.getExitoso());
        assertEquals("LOGIN", row.getOperacion());
        assertEquals("Usuario", row.getEntidad());
        assertEquals("DESCONOCIDA", row.getDireccionIp());
        var detail = new ObjectMapper().readTree(row.getDetalle());
        assertEquals(2, detail.size());
        assertEquals(email, detail.path("emailIntentado").asText());
        assertEquals("CREDENCIALES_INVALIDAS", detail.path("motivo").asText());
        assertFalse(row.getDetalle().contains("\n"), "El detalle debe ser JSON estructurado");
    }

    @Test
    void testRegistrarGuardaAuditoriaCorrectamente() {
        auditoriaService.registrar(
                "test@example.com",
                "LOGIN",
                "Usuario",
                1L,
                "{\"email\":\"test@example.com\"}",
                "192.168.1.1",
                true
        );

        verify(auditoriaRepository).save(auditoriaCaptor.capture());
        Auditoria guardada = auditoriaCaptor.getValue();

        assertNotNull(guardada);
        assertEquals("test@example.com", guardada.getUsuarioEmail());
        assertEquals("LOGIN", guardada.getOperacion());
        assertEquals("Usuario", guardada.getEntidad());
        assertEquals(1L, guardada.getIdEntidad());
        assertEquals("{\"email\":\"test@example.com\"}", guardada.getDetalle());
        assertEquals("192.168.1.1", guardada.getDireccionIp());
        assertTrue(guardada.getExitoso());
        assertNotNull(guardada.getFechaHora());
    }

    @Test
    void testRegistrarOperacionFallida() {
        auditoriaService.registrar(
                "user@fail.com",
                "ALTA",
                "Estudiante",
                null,
                "{\"error\":\"Email duplicado\"}",
                "10.0.0.1",
                false
        );

        verify(auditoriaRepository).save(auditoriaCaptor.capture());
        Auditoria guardada = auditoriaCaptor.getValue();

        assertFalse(guardada.getExitoso());
        assertNull(guardada.getIdEntidad());
        assertEquals("ALTA", guardada.getOperacion());
    }

    @Test
    void listar_sinFiltros_consultaTodaLaBitacora() {
        List<AuditoriaResponseDto> esperado = List.of(AuditoriaResponseDto.builder().id(1L).build());
        when(auditoriaRepository.listarPorPeriodo(isNull(), isNull())).thenReturn(List.of(new Auditoria()));
        when(auditoriaMapper.toResponseList(any())).thenReturn(esperado);

        List<AuditoriaResponseDto> resultado = auditoriaService.listar(new AuditoriaFiltroDto());

        assertEquals(esperado, resultado);
        verify(auditoriaRepository).listarPorPeriodo(null, null);
    }

    @Test
    void listar_filtroNulo_consultaTodaLaBitacora() {
        when(auditoriaRepository.listarPorPeriodo(isNull(), isNull())).thenReturn(List.of());
        when(auditoriaMapper.toResponseList(any())).thenReturn(List.of());

        assertNotNull(auditoriaService.listar(null));

        verify(auditoriaRepository).listarPorPeriodo(null, null);
    }

    @Test
    void listar_conPeriodo_acotaDesdeElInicioDelDiaHastaElFinDelDia() {
        LocalDate hoy = LocalDate.now();
        LocalDate inicio = hoy.minusDays(7);
        AuditoriaFiltroDto filtro = AuditoriaFiltroDto.builder()
                .fechaInicio(inicio)
                .fechaFin(hoy)
                .build();

        LocalDateTime desdeEsperado = inicio.atStartOfDay();
        LocalDateTime hastaEsperado = hoy.atTime(LocalTime.MAX);

        when(auditoriaRepository.listarPorPeriodo(desdeEsperado, hastaEsperado)).thenReturn(List.of());
        when(auditoriaMapper.toResponseList(any())).thenReturn(List.of());

        auditoriaService.listar(filtro);

        verify(auditoriaRepository).listarPorPeriodo(desdeEsperado, hastaEsperado);
    }

    @Test
    void listar_fechaInicioPosteriorAHoy_lanzaBusinessException() {
        AuditoriaFiltroDto filtro = AuditoriaFiltroDto.builder()
                .fechaInicio(LocalDate.now().plusDays(1))
                .build();

        BusinessException ex = assertThrows(BusinessException.class, () -> auditoriaService.listar(filtro));

        assertEquals("La fecha de inicio no puede ser posterior a la fecha actual.", ex.getMessage());
        verify(auditoriaRepository, never()).listarPorPeriodo(any(), any());
        verifyNoInteractions(auditoriaMapper);
    }

    @Test
    void listar_fechaFinAnteriorAHoy_lanzaBusinessException() {
        AuditoriaFiltroDto filtro = AuditoriaFiltroDto.builder()
                .fechaFin(LocalDate.now().minusDays(1))
                .build();

        BusinessException ex = assertThrows(BusinessException.class, () -> auditoriaService.listar(filtro));

        assertEquals("La fecha de fin no puede ser anterior a la fecha actual.", ex.getMessage());
        verify(auditoriaRepository, never()).listarPorPeriodo(any(), any());
        verifyNoInteractions(auditoriaMapper);
    }

    @Test
    void listar_fechaInicioHoyYFechaFinHoy_esValido() {
        LocalDate hoy = LocalDate.now();
        AuditoriaFiltroDto filtro = AuditoriaFiltroDto.builder().fechaInicio(hoy).fechaFin(hoy).build();

        when(auditoriaRepository.listarPorPeriodo(any(), any())).thenReturn(List.of());
        when(auditoriaMapper.toResponseList(any())).thenReturn(List.of());

        assertDoesNotThrow(() -> auditoriaService.listar(filtro));
    }
}
