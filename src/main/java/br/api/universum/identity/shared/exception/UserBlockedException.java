package br.api.universum.identity.shared.exception;

import org.springframework.http.HttpStatus;

/** A conta está temporariamente bloqueada por excesso de tentativas de login falhas. Responde 423. */
public class UserBlockedException extends ApiException {

    public UserBlockedException() {
        super(HttpStatus.LOCKED, "Account temporarily locked due to multiple failed attempts. Try again later.");
    }
}
