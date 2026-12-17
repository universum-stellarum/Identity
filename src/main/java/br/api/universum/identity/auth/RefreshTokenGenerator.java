package br.api.universum.identity.auth;

import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Gera o refresh token como um UUID aleatório (versão 4, 122 bits aleatórios).
 */
@Component
class RefreshTokenGenerator {

    public String generate() {
        return UUID.randomUUID().toString();
    }
}
