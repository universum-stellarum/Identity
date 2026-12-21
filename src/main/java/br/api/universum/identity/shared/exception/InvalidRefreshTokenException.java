package br.api.universum.identity.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * O refresh token informado é desconhecido, já foi revogado, expirou ou pertence a um usuário que não
 * existe mais. Responde 401: o cliente precisa fazer login de novo.
 */
public class InvalidRefreshTokenException extends ApiException {

    public InvalidRefreshTokenException() {
        super(HttpStatus.UNAUTHORIZED, "Refresh token is invalid, revoked, or expired.");
    }
}
