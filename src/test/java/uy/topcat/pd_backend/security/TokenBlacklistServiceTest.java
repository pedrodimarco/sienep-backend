package uy.topcat.pd_backend.security;

import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenBlacklistServiceTest {

    private final TokenBlacklistService service = new TokenBlacklistService();

    @Test
    void tokenNoRevocado_noEstaEnLaLista() {
        assertFalse(service.estaRevocado("jti-desconocido"));
    }

    @Test
    void jtiNulo_noEstaRevocado() {
        assertFalse(service.estaRevocado(null));
    }

    @Test
    void tokenRevocado_quedaRechazadoHastaSuExpiracion() {
        service.revocar("jti-1", Instant.now().plusSeconds(600));

        assertTrue(service.estaRevocado("jti-1"));
    }

    @Test
    void tokenRevocadoYaVencido_seDescartaAlConsultarlo() {
        service.revocar("jti-viejo", Instant.now().minusSeconds(1));

        assertFalse(service.estaRevocado("jti-viejo"));
        assertEquals(0, service.cantidadRevocados());
    }

    @Test
    void limpiarExpirados_soloBorraLosVencidos() {
        service.revocar("jti-vigente", Instant.now().plusSeconds(600));
        service.revocar("jti-vencido", Instant.now().minusSeconds(1));

        service.limpiarExpirados();

        assertEquals(1, service.cantidadRevocados());
        assertTrue(service.estaRevocado("jti-vigente"));
    }
}
