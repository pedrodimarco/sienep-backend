package uy.topcat.pd_backend.repository;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uy.topcat.pd_backend.model.TokenRevocado;

public interface TokenRevocadoRepository extends JpaRepository<TokenRevocado, String> {
    boolean existsByJtiHashAndExpiracionAfter(String jtiHash, Instant ahora);

    long countByExpiracionAfter(Instant ahora);

    @Modifying
    @Query(value = """
            INSERT INTO proyecto.tokens_revocados (jti_hash, expiracion) VALUES (:hash, :expiracion)
            ON CONFLICT (jti_hash) DO UPDATE
            SET expiracion = GREATEST(proyecto.tokens_revocados.expiracion, EXCLUDED.expiracion)
            """, nativeQuery = true)
    void revocar(@Param("hash") String hash, @Param("expiracion") Instant expiracion);

    @Modifying
    @Query(value = "DELETE FROM proyecto.tokens_revocados WHERE expiracion <= :ahora", nativeQuery = true)
    int eliminarExpirados(@Param("ahora") Instant ahora);
}
