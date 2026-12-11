package uy.topcat.pd_backend.security;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uy.topcat.pd_backend.repository.TokenRevocadoRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {
    @Mock TokenRevocadoRepository repository;
    @InjectMocks TokenBlacklistService service;

    @Test
    void revocacionGuardaHashEstable_yNuncaElIdentificadorEnClaro() {
        Instant expiration = Instant.now().plusSeconds(600);
        service.revocar("jti-1", expiration);
        var hash = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(repository).revocar(hash.capture(), eq(expiration));
        assertTrue(hash.getValue().matches("[0-9a-f]{64}"));
        assertNotEquals("jti-1", hash.getValue());
        when(repository.existsByJtiHashAndExpiracionAfter(eq(hash.getValue()), any())).thenReturn(true);
        assertTrue(service.estaRevocado("jti-1"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void identificadorAusente_noSeConsultaNiSeGuarda(String jti) {
        assertFalse(service.estaRevocado(jti));
        assertThrows(IllegalArgumentException.class, () -> service.revocar(jti, Instant.now().plusSeconds(60)));
        verifyNoInteractions(repository);
    }

    @Test
    void sinExpiracion_noSeGuarda() {
        assertThrows(IllegalArgumentException.class, () -> service.revocar("jti", null));
        verifyNoInteractions(repository);
    }

    @Test
    void tokenYaVencido_noSePersiste() {
        service.revocar("jti-vencido", Instant.EPOCH);
        verifyNoInteractions(repository);
    }

    @Test
    void consultaUsaHashConocido_yNoRetieneUnaRespuestaAnteriorEnMemoria() {
        String hash = "5964da055ae31cf8eb7230e190a504899c6f60f07f9f1cd3cade9fbf226e8c28";
        when(repository.existsByJtiHashAndExpiracionAfter(eq(hash), any())).thenReturn(false, true);
        assertFalse(service.estaRevocado("jti-1"));
        assertTrue(service.estaRevocado("jti-1"));
        verify(repository, times(2)).existsByJtiHashAndExpiracionAfter(eq(hash), any());
    }

    @Test
    void falloDePersistencia_noSeIgnoraNiSeReemplazaPorUnaListaLocal() {
        var error = new IllegalStateException("Base no disponible");
        doThrow(error).when(repository).revocar(anyString(), any());
        assertSame(error, assertThrows(IllegalStateException.class,
                () -> service.revocar("jti-1", Instant.now().plusSeconds(60))));
        when(repository.existsByJtiHashAndExpiracionAfter(anyString(), any())).thenThrow(error);
        assertSame(error, assertThrows(IllegalStateException.class, () -> service.estaRevocado("jti-1")));
    }

    @Test
    void limpiezaUsaElInstanteActual_yCuentaSoloRevocacionesVigentes() {
        Instant before = Instant.now();
        service.limpiarExpirados();
        verify(repository).eliminarExpirados(argThat(now -> !now.isBefore(before) && !now.isAfter(Instant.now())));
        when(repository.countByExpiracionAfter(any())).thenReturn(2L);
        assertEquals(2L, service.cantidadRevocados());
    }
}
