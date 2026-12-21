package br.api.universum.identity.key;

import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

/**
 * Gera pares de chaves RSA de 2048 bits, em Base64 (pública em X.509, privada em PKCS#8).
 */
@Component
public class SigningKeyGenerator {

    private static final int KEY_SIZE = 2048;

    public GeneratedKeyPair generate() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(KEY_SIZE);
            KeyPair pair = generator.generateKeyPair();
            return new GeneratedKeyPair(
                    Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()),
                    Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded())
            );
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to generate JWT signing key", e);
        }
    }

    /**
     * @param publicKey  Base64 da chave pública codificada em X.509
     * @param privateKey Base64 da chave privada codificada em PKCS#8
     */
    public record GeneratedKeyPair(String publicKey, String privateKey) {
    }
}
