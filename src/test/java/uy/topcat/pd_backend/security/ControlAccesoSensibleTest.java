package uy.topcat.pd_backend.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import uy.topcat.pd_backend.dto.EstudianteResponseDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ControlAccesoSensibleTest {

    private final ControlAccesoSensible controlAcceso = new ControlAccesoSensible();

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarCon(String role) {
        var auth = new UsernamePasswordAuthenticationToken(
                "user", null, List.of(new SimpleGrantedAuthority(role)));
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
    }

    private EstudianteResponseDto estudianteConSensibles() {
        EstudianteResponseDto dto = new EstudianteResponseDto();
        dto.setNombre("Ana");
        dto.setDireccion("Calle 123");
        dto.setSistemaSalud("ASSE");
        dto.setMotivoDerivacion("Motivo X");
        dto.setObservaciones("Obs");
        dto.setObservacionesConfidenciales("Confidencial");
        return dto;
    }

    @Test
    void adminConservaCamposSensibles() {
        autenticarCon("ROLE_ADMIN");

        EstudianteResponseDto dto = controlAcceso.aplicar(estudianteConSensibles());

        assertTrue(controlAcceso.puedeVerDatosSensibles());
        assertEquals("Calle 123", dto.getDireccion());
        assertEquals("ASSE", dto.getSistemaSalud());
        assertEquals("Confidencial", dto.getObservacionesConfidenciales());
    }

    @Test
    void funcionarioConservaCamposSensibles() {
        autenticarCon("ROLE_FUNCIONARIO");

        EstudianteResponseDto dto = controlAcceso.aplicar(estudianteConSensibles());

        assertTrue(controlAcceso.puedeVerDatosSensibles());
        assertEquals("Motivo X", dto.getMotivoDerivacion());
    }

    @Test
    void estudianteNoVeCamposSensibles() {
        autenticarCon("ROLE_ESTUDIANTE");

        EstudianteResponseDto dto = controlAcceso.aplicar(estudianteConSensibles());

        assertFalse(controlAcceso.puedeVerDatosSensibles());
        assertEquals("Ana", dto.getNombre(), "los datos básicos se conservan");
        assertNull(dto.getDireccion());
        assertNull(dto.getSistemaSalud());
        assertNull(dto.getMotivoDerivacion());
        assertNull(dto.getObservaciones());
        assertNull(dto.getObservacionesConfidenciales());
    }

    @Test
    void sinAutenticacionRedactaTodo() {
        SecurityContextHolder.clearContext();

        EstudianteResponseDto dto = controlAcceso.aplicar(estudianteConSensibles());

        assertFalse(controlAcceso.puedeVerDatosSensibles());
        assertNull(dto.getObservacionesConfidenciales());
    }

    @Test
    void instanciaRedactaComentarioYEstudianteEmbebido() {
        autenticarCon("ROLE_ESTUDIANTE");

        InstanciaResponseDto instancia = new InstanciaResponseDto();
        instancia.setComentarioConfidencial("comentario secreto");
        instancia.setEstudiante(estudianteConSensibles());

        controlAcceso.aplicar(instancia);

        assertNull(instancia.getComentarioConfidencial());
        assertNull(instancia.getEstudiante().getObservacionesConfidenciales());
    }

    @Test
    void instanciaPrivilegiadaConservaComentario() {
        autenticarCon("ROLE_ADMIN");

        InstanciaResponseDto instancia = new InstanciaResponseDto();
        instancia.setComentarioConfidencial("comentario secreto");
        instancia.setEstudiante(estudianteConSensibles());

        controlAcceso.aplicar(instancia);

        assertEquals("comentario secreto", instancia.getComentarioConfidencial());
        assertEquals("Confidencial", instancia.getEstudiante().getObservacionesConfidenciales());
    }
}
