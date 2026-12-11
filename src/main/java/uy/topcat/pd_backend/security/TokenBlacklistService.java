package uy.topcat.pd_backend.security;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uy.topcat.pd_backend.repository.TokenRevocadoRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TokenBlacklistService {

    private final TokenRevocadoRepository tokenRevocadoRepository;

    @Transactional
    public void revocar(String jti, Instant expiracion) {
        if (jti == null || jti.isBlank() || expiracion == null) {
            throw new IllegalArgumentException("La revocación requiere un identificador y una expiración válidos.");
        }
        if (expiracion.isAfter(Instant.now())) {
            tokenRevocadoRepository.revocar(hashJti(jti), expiracion);
        }
    }

    public boolean estaRevocado(String jti) {
        if (jti == null || jti.isBlank()) {
            return false;
        }
        return tokenRevocadoRepository.existsByJtiHashAndExpiracionAfter(hashJti(jti), Instant.now());
    }

    public long cantidadRevocados() {
        return tokenRevocadoRepository.countByExpiracionAfter(Instant.now());
    }

    @Transactional
    @Scheduled(fixedRateString = "${app.scheduler.limpieza-tokens-ms:900000}")
    public void limpiarExpirados() {
        tokenRevocadoRepository.eliminarExpirados(Instant.now());
    }

    private String hashJti(String jti) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(jti.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible.", e);
        }
    }
}
