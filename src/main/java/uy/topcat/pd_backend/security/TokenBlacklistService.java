package uy.topcat.pd_backend.security;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class TokenBlacklistService {

    private final Map<String, Instant> revocados = new ConcurrentHashMap<>();

    public void revocar(String jti, Instant expiracion) {
        revocados.put(jti, expiracion);
    }

    public boolean estaRevocado(String jti) {
        if (jti == null) {
            return false;
        }

        Instant expiracion = revocados.get(jti);

        if (expiracion == null) {
            return false;
        }

        if (expiracion.isBefore(Instant.now())) {
            revocados.remove(jti);
            return false;
        }

        return true;
    }

    public int cantidadRevocados() {
        return revocados.size();
    }

    @Scheduled(fixedRateString = "${app.scheduler.limpieza-tokens-ms:900000}")
    public void limpiarExpirados() {
        Instant ahora = Instant.now();
        revocados.entrySet().removeIf(entrada -> entrada.getValue().isBefore(ahora));
    }
}
