package br.api.universum.identity.shared.exception;

import org.springframework.http.HttpStatus;

/** O e-mail ou a senha informados no login são inválidos. Responde 401. */
public class InvalidCredentialsException extends ApiException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "Invalid credentials.");
    }
}
