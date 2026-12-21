package br.api.universum.identity.key;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Armazena a chave que assina os access tokens (registro único, veja {@link SigningKey}).
 */
public interface SigningKeyRepository extends JpaRepository<SigningKey, Integer> {

    /**
     * Carrega o registro da chave, com o par já gerado ou ainda vazio. Vazio quando o próprio
     * registro não existe (migration V2 ausente).
     */
    default Optional<SigningKey> find() {
        return findById(SigningKey.SINGLETON_ID);
    }
}
