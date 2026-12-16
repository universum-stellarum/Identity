package br.api.universum.identity.key;

import br.api.universum.identity.key.SigningKeyGenerator.GeneratedKeyPair;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
public class SigningKeyService {

    private final SigningKeyRepository keys;
    private final SigningKeyGenerator generator;
    private final Clock clock;

    public SigningKeyService(SigningKeyRepository keys, SigningKeyGenerator generator, Clock clock) {
        this.keys = keys;
        this.generator = generator;
        this.clock = clock;
    }

    /**
     * Devolve a chave de assinatura, gerando o par na primeira vez em que o serviço sobe. Depois disso,
     * a mesma chave é reaproveitada em todas as subidas.
     */
    @Transactional
    public SigningKey initialize() {
        SigningKey key = keys.find().orElseThrow(
                () -> new IllegalStateException("JWT signing key row is missing. Apply Flyway migration V2.")
        );
        if (!key.isInitialized()) {
            GeneratedKeyPair pair = generator.generate();
            key.initialize(UUID.randomUUID(), pair.publicKey(), pair.privateKey(), clock.instant());
            keys.save(key);
        }
        return key;
    }
}
