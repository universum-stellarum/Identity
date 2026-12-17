package br.api.universum.identity.key;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.util.Assert;

import java.time.Instant;
import java.util.UUID;

/**
 * O par de chaves RSA que assina os access tokens. É gerado uma única vez, na primeira subida do
 * serviço, e nunca é substituído.
 *
 * <p>As chaves ficam codificadas em Base64: a pública em X.509 e a privada em PKCS#8.</p>
 *
 * <p>Fica numa única linha, criada vazia pela migration V2 e preenchida na primeira subida.</p>
 */
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "jwt_signing_key")
public class SigningKey {

    public static final String ALGORITHM = "RS256";
    public static final int SINGLETON_ID = 1;

    @Id
    private Integer id;

    @Column(name = "key_id")
    private UUID keyId;

    @Column(name = "public_key", columnDefinition = "TEXT")
    private String publicKey;

    @Column(name = "private_key", columnDefinition = "TEXT")
    private String privateKey;

    @Column(name = "rotated_at")
    private Instant rotatedAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * Exigido pelo JPA.
     */
    protected SigningKey() {
    }

    private SigningKey(UUID keyId, String publicKey, String privateKey, Instant rotatedAt) {
        this.id = SINGLETON_ID;
        this.keyId = keyId;
        this.publicKey = publicKey;
        this.privateKey = privateKey;
        this.rotatedAt = rotatedAt;
    }

    /**
     * Reconstrói a chave num estado conhecido. Os campos da chave ficam {@code null} enquanto nenhum par foi gerado.
     */
    public static SigningKey restore(
            UUID keyId,
            String publicKey,
            String privateKey,
            Instant rotatedAt
    ) {
        return new SigningKey(keyId, publicKey, privateKey, rotatedAt);
    }

    /**
     * {@code false} enquanto o primeiro par de chaves ainda não foi gerado.
     */
    public boolean isInitialized() {
        return keyId != null;
    }

    /**
     * Grava o primeiro par de chaves, todo de uma vez. Com entrada inválida, nada muda.
     *
     * @throws IllegalStateException se a chave já foi gerada: ela nunca é substituída
     */
    public void initialize(UUID keyId, String publicKey, String privateKey, Instant rotatedAt) {

        if (isInitialized()) {
            throw new IllegalStateException("JWT signing key is already initialized.");
        }

        Assert.notNull(keyId, "KeyId is required.");
        Assert.hasText(publicKey, "PublicKey is required.");
        Assert.hasText(privateKey, "PrivateKey is required.");
        Assert.notNull(rotatedAt, "RotatedAt is required.");

        this.keyId = keyId;
        this.publicKey = publicKey;
        this.privateKey = privateKey;
        this.rotatedAt = rotatedAt;
    }

    public Integer getId() {
        return id;
    }

    public UUID getKeyId() {
        return keyId;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public String getPrivateKey() {
        return privateKey;
    }

    public Instant getRotatedAt() {
        return rotatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
