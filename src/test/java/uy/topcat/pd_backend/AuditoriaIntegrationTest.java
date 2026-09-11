package uy.topcat.pd_backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import uy.topcat.pd_backend.model.Auditoria;
import uy.topcat.pd_backend.repository.AuditoriaRepository;
import uy.topcat.pd_backend.service.AuditoriaService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AuditoriaIntegrationTest {

    @Autowired
    private AuditoriaService auditoriaService;

    @Autowired
    private AuditoriaRepository auditoriaRepository;

    @Test
    void contextLoads() {
        assertNotNull(auditoriaService);
        assertNotNull(auditoriaRepository);
    }

    @Test
    void testRegistrarYPersistirAuditoria() {
        auditoriaService.registrar(
                "test-integration@example.com",
                "LOGIN",
                "Usuario",
                1L,
                "{\"email\":\"test-integration@example.com\"}",
                "127.0.0.1",
                true
        );

        List<Auditoria> registros = auditoriaRepository.findAll();

        assertFalse(registros.isEmpty());
        Auditoria ultimo = registros.get(registros.size() - 1);
        assertEquals("test-integration@example.com", ultimo.getUsuarioEmail());
        assertEquals("LOGIN", ultimo.getOperacion());
        assertEquals("Usuario", ultimo.getEntidad());
        assertEquals(1L, ultimo.getIdEntidad());
        assertEquals("{\"email\":\"test-integration@example.com\"}", ultimo.getDetalle());
        assertEquals("127.0.0.1", ultimo.getDireccionIp());
        assertTrue(ultimo.getExitoso());
        assertNotNull(ultimo.getFechaHora());
        assertNotNull(ultimo.getId());
    }

    @Test
    void testRegistrarOperacionFallida() {
        auditoriaService.registrar(
                "fail@test.com",
                "ALTA",
                "Estudiante",
                null,
                "{\"error\":\"Cédula duplicada\"}",
                "10.0.0.1",
                false
        );

        List<Auditoria> registros = auditoriaRepository.findAll();
        assertFalse(registros.isEmpty());
        Auditoria ultimo = registros.get(registros.size() - 1);
        assertFalse(ultimo.getExitoso());
        assertNull(ultimo.getIdEntidad());
    }
}
