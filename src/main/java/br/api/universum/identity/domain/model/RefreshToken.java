package br.api.universum.identity.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static br.api.universum.identity.domain.model.Guard.requireNonNull;
import static br.api.universum.identity.domain.model.Guard.requireText;

/**
 * Uma sessão aberta no login. O cliente guarda o valor do token; o banco guarda só o hash.
 * Cada refresh revoga o token usado e emite outro (rotação).
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken extends BaseEntity<UUID> {

    /**
     * Gerado no primeiro save; {@code null} até lá.
     */
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    /**
     * SHA-256 em hex do refresh token. O valor original nunca é persistido.
     */
    @Column(name = "token_hash", nullable = false, unique = true, updatable = false)
    private String tokenHash;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "expiry_date", nullable = false, updatable = false)
    private Instant expiryDate;

    @Column(nullable = false)
    private boolean revoked;

    /** Exigido pelo JPA. */
    protected RefreshToken() {
    }

    private RefreshToken(UUID id, String tokenHash, UUID userId, Instant expiryDate, boolean revoked) {
        this.id = id;
        this.tokenHash = tokenHash;
        this.userId = userId;
        this.expiryDate = expiryDate;
        this.revoked = revoked;
    }

    /** Cria um token novo, não revogado, que expira em {@code now + validFor}. */
    public static RefreshToken issue(
            String tokenHash,
            UUID userId,
            Instant now,
            Duration validFor
    ) {
        return new RefreshToken(
                null,
                requireText(tokenHash, "Token hash is required."),
                requireNonNull(userId, "User is required."),
                now.plus(validFor),
                false
        );
    }

    /**
     * Reconstrói um token num estado conhecido, como viria do armazenamento.
     */
    public static RefreshToken restore(
            UUID id,
            String tokenHash,
            UUID userId,
            Instant expiryDate,
            boolean revoked
    ) {
        return new RefreshToken(id, tokenHash, userId, expiryDate, revoked);
    }

    /** {@code true} a partir do instante de expiração, inclusive. */
    public boolean isExpired(Instant now) {
        return !expiryDate.isAfter(now);
    }

    /** Marca o token como usado ou encerrado; ele não pode mais ser trocado por um novo par. */
    public void revoke() {
        this.revoked = true;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public UUID getUserId() {
        return userId;
    }

    public Instant getExpiryDate() {
        return expiryDate;
    }

    public boolean isRevoked() {
        return revoked;
    }
}
