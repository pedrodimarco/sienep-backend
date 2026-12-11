package uy.topcat.pd_backend.config;

import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.EstudianteDto;
import uy.topcat.pd_backend.service.AuditoriaService;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuditAspectTest {

    @Mock
    private AuditoriaService auditoriaService;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Captor
    private ArgumentCaptor<String> emailCaptor;
    @Captor
    private ArgumentCaptor<String> operacionCaptor;
    @Captor
    private ArgumentCaptor<String> entidadCaptor;
    @Captor
    private ArgumentCaptor<Long> idEntidadCaptor;
    @Captor
    private ArgumentCaptor<String> detalleCaptor;
    @Captor
    private ArgumentCaptor<String> ipCaptor;

    private AuditAspect auditAspect;

    @AfterEach
    void limpiarContextoDeSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @BeforeEach
    void setUp() {
        auditAspect = new AuditAspect(auditoriaService);

        SecurityContext securityContext = mock(SecurityContext.class);
        Authentication authentication = mock(Authentication.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("admin@test.com");
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    void testAuditAltaExitosa() throws Throwable {
        Auditable auditable = crearAuditable(Operacion.ALTA, "Estudiante");
        Object resultado = new Object() {
            @SuppressWarnings("unused")
            public Long getId() { return 42L; }
        };
        when(joinPoint.proceed()).thenReturn(resultado);
        when(joinPoint.getArgs()).thenReturn(new Object[]{new Object()});
        when(joinPoint.getTarget()).thenReturn(new EstudianteService());

        Object resultadoObtenido = auditAspect.audit(joinPoint, auditable);

        assertSame(resultado, resultadoObtenido);
        verify(auditoriaService).registrar(
                emailCaptor.capture(),
                operacionCaptor.capture(),
                entidadCaptor.capture(),
                idEntidadCaptor.capture(),
                anyString(),
                anyString(),
                anyBoolean()
        );
        assertEquals("admin@test.com", emailCaptor.getValue());
        assertEquals("ALTA", operacionCaptor.getValue());
        assertEquals("Estudiante", entidadCaptor.getValue());
        assertEquals(42L, idEntidadCaptor.getValue());
    }

    @Test
    void testAuditBajaExitosa() throws Throwable {
        Auditable auditable = crearAuditable(Operacion.BAJA, "Carrera");
        when(joinPoint.proceed()).thenReturn(null);
        when(joinPoint.getArgs()).thenReturn(new Object[]{99L});
        when(joinPoint.getTarget()).thenReturn(new CarreraServiceTestMock());

        auditAspect.audit(joinPoint, auditable);

        verify(auditoriaService).registrar(
                anyString(), anyString(), anyString(),
                idEntidadCaptor.capture(),
                anyString(), anyString(), anyBoolean()
        );
        assertEquals(99L, idEntidadCaptor.getValue());
    }

    @Test
    void testAuditOperacionFallida() throws Throwable {
        Auditable auditable = crearAuditable(Operacion.MODIFICACION, "Rol");
        when(joinPoint.proceed()).thenThrow(new RuntimeException("Error de prueba"));
        when(joinPoint.getArgs()).thenReturn(new Object[]{1L, new Object()});
        when(joinPoint.getTarget()).thenReturn(new RolServiceTestMock());
        // RolServiceTestMock doesn't end with 'Service', so full name is used - this is intentional

        assertThrows(RuntimeException.class, () -> auditAspect.audit(joinPoint, auditable));

        verify(auditoriaService).registrarFallo(
                anyString(),
                operacionCaptor.capture(),
                anyString(),
                any(),
                detalleCaptor.capture(),
                anyString()
        );
        assertEquals("MODIFICACION", operacionCaptor.getValue());
        assertTrue(detalleCaptor.getValue().contains("Error de prueba"));
    }

    @Test
    void falloDeAuditoriaSecundario_noOcultaLaExcepcionOriginal() throws Throwable {
        var original = new IllegalArgumentException("Operación rechazada");
        var secundario = new IllegalStateException("Auditoría no disponible");
        when(joinPoint.proceed()).thenThrow(original);
        when(joinPoint.getArgs()).thenReturn(new Object[]{1L});
        doThrow(secundario).when(auditoriaService).registrarFallo(
                anyString(), anyString(), anyString(), any(), anyString(), anyString());

        var exception = assertThrows(IllegalArgumentException.class,
                () -> auditAspect.audit(joinPoint, crearAuditable(Operacion.BAJA, "Rol")));

        assertSame(original, exception);
        assertArrayEquals(new Throwable[]{secundario}, exception.getSuppressed());
    }

    @Test
    void fallaAuditoriaExitosa_propagaErrorYRegistraFalloPorSeparado() throws Throwable {
        var original = new IllegalStateException("No se pudo guardar auditoría");
        when(joinPoint.proceed()).thenReturn(null);
        when(joinPoint.getArgs()).thenReturn(new Object[]{42L});
        doThrow(original).when(auditoriaService).registrar(
                anyString(), anyString(), anyString(), any(), anyString(), anyString(), eq(true));

        assertSame(original, assertThrows(IllegalStateException.class,
                () -> auditAspect.audit(joinPoint, crearAuditable(Operacion.MODIFICACION, "Usuario", false))));
        verify(auditoriaService).registrarFallo(eq("admin@test.com"), eq("MODIFICACION"), eq("Usuario"),
                isNull(), eq("{\"error\":\"La operación no pudo completarse\"}"), anyString());
    }

    @Test
    void testAuditConUsuarioAnonimo() throws Throwable {
        SecurityContextHolder.clearContext();

        Auditable auditable = crearAuditable(Operacion.BAJA, "Test");
        when(joinPoint.proceed()).thenReturn(null);
        when(joinPoint.getArgs()).thenReturn(new Object[]{1L});
        when(joinPoint.getTarget()).thenReturn(new Object());

        auditAspect.audit(joinPoint, auditable);

        verify(auditoriaService).registrar(
                emailCaptor.capture(),
                anyString(), anyString(), any(),
                anyString(), anyString(), anyBoolean()
        );
        assertEquals("ANÓNIMO", emailCaptor.getValue());
    }

    @Test
    void testInferirEntidadStripaService() throws Throwable {
        Auditable auditable = crearAuditable(Operacion.ALTA, "");
        when(joinPoint.proceed()).thenReturn(null);
        when(joinPoint.getArgs()).thenReturn(new Object[]{new Object()});
        when(joinPoint.getTarget()).thenReturn(new CarreraService());

        auditAspect.audit(joinPoint, auditable);

        verify(auditoriaService).registrar(
                anyString(), anyString(),
                entidadCaptor.capture(),
                any(), anyString(), anyString(), anyBoolean()
        );
        assertEquals("Carrera", entidadCaptor.getValue());
    }

    @Test
    void testInferirEntidadUsaNombreCompletoSiNoTerminaEnService() throws Throwable {
        Auditable auditable = crearAuditable(Operacion.ALTA, "");
        when(joinPoint.proceed()).thenReturn(null);
        when(joinPoint.getArgs()).thenReturn(new Object[]{new Object()});
        when(joinPoint.getTarget()).thenReturn(new CarreraServiceTestMock());

        auditAspect.audit(joinPoint, auditable);

        verify(auditoriaService).registrar(
                anyString(), anyString(),
                entidadCaptor.capture(),
                any(), anyString(), anyString(), anyBoolean()
        );
        assertEquals("CarreraServiceTestMock", entidadCaptor.getValue());
    }

    @Test
    void testDetalleParaBaja() throws Throwable {
        Auditable auditable = crearAuditable(Operacion.BAJA, "");
        when(joinPoint.proceed()).thenReturn(null);
        when(joinPoint.getArgs()).thenReturn(new Object[]{7L});
        when(joinPoint.getTarget()).thenReturn(new Object());

        auditAspect.audit(joinPoint, auditable);

        verify(auditoriaService).registrar(
                anyString(), anyString(), anyString(),
                any(), detalleCaptor.capture(),
                anyString(), anyBoolean()
        );
        assertTrue(detalleCaptor.getValue().contains("7"));
    }

    @Test
    void testDetalleOmitidoCuandoIncluirDetalleEsFalse() throws Throwable {
        Auditable auditable = crearAuditable(Operacion.LOGOUT, "Usuario", false);
        when(joinPoint.proceed()).thenReturn(null);
        when(joinPoint.getArgs()).thenReturn(new Object[]{"jwt.super.secreto"});
        when(joinPoint.getTarget()).thenReturn(new Object());

        auditAspect.audit(joinPoint, auditable);

        verify(auditoriaService).registrar(
                anyString(), anyString(), anyString(),
                any(), detalleCaptor.capture(),
                anyString(), anyBoolean()
        );
        assertEquals("{}", detalleCaptor.getValue());
    }

    @Test
    void testDetalleEnmascaraLaPassword() throws Throwable {
        EstudianteDto dto = new EstudianteDto();
        dto.setNombre("Ana");
        dto.setEmail("ana@example.com");
        dto.setPassword("SuperSecreta1");
        dto.setFechaNacimiento(LocalDate.of(2000, 3, 15));

        Auditable auditable = crearAuditable(Operacion.ALTA, "Estudiante");
        when(joinPoint.proceed()).thenReturn(null);
        when(joinPoint.getArgs()).thenReturn(new Object[]{dto});
        when(joinPoint.getTarget()).thenReturn(new EstudianteService());

        auditAspect.audit(joinPoint, auditable);

        verify(auditoriaService).registrar(
                anyString(), anyString(), anyString(),
                any(), detalleCaptor.capture(),
                anyString(), anyBoolean()
        );

        String detalle = detalleCaptor.getValue();

        assertFalse(
                detalle.contains("SuperSecreta1"),
                "La password no puede quedar en texto plano"
        );
        assertTrue(detalle.contains("\"password\":\"***\""));
        assertTrue(detalle.contains("Ana"));
        assertTrue(
                detalle.contains("15/03/2000"),
                "Las fechas deben serializarse en vez de dejar el detalle vacío"
        );
    }

    @Test
    void testDetalleEnmascaraCamposSensiblesAnidados() throws Throwable {
        Map<String, Object> dto = Map.of(
                "nombre", "algo",
                "credenciales", Map.of(
                        "token", "abc123",
                        "clave", "xyz789"
                )
        );

        Auditable auditable =
                crearAuditable(Operacion.MODIFICACION, "Test");

        when(joinPoint.proceed()).thenReturn(null);
        when(joinPoint.getArgs()).thenReturn(new Object[]{dto});
        when(joinPoint.getTarget()).thenReturn(new Object());

        auditAspect.audit(joinPoint, auditable);

        verify(auditoriaService).registrar(
                anyString(), anyString(), anyString(),
                any(), detalleCaptor.capture(),
                anyString(), anyBoolean()
        );

        String detalle = detalleCaptor.getValue();

        assertFalse(detalle.contains("abc123"));
        assertFalse(detalle.contains("xyz789"));
        assertTrue(detalle.contains("algo"));
    }

    private Auditable crearAuditable(Operacion operacion, String entidad) {
        return crearAuditable(operacion, entidad, true);
    }

    private Auditable crearAuditable(Operacion operacion, String entidad, boolean incluirDetalle) {
        return new Auditable() {
            @Override public Class<? extends java.lang.annotation.Annotation> annotationType() { return Auditable.class; }
            @Override public Operacion operacion() { return operacion; }
            @Override public String entidad() { return entidad; }
            @Override public boolean incluirDetalle() { return incluirDetalle; }
        };
    }

    static class EstudianteServiceTestMock {}
    static class CarreraServiceTestMock {}
    static class RolServiceTestMock {}
    static class CarreraService {}
    static class EstudianteService {}
}
