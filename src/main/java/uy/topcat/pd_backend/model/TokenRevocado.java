package uy.topcat.pd_backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "tokens_revocados", schema = "proyecto")
public class TokenRevocado {
    @Id
    @Column(name = "jti_hash", length = 64, nullable = false)
    private String jtiHash;

    @Column(name = "expiracion", nullable = false)
    private Instant expiracion;
}
