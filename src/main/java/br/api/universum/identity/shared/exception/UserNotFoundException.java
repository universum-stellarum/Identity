package br.api.universum.identity.shared.exception;

import org.springframework.http.HttpStatus;

/** O usuário solicitado não existe. Responde 404. */
public class UserNotFoundException extends ApiException {

    public UserNotFoundException() {
        super(HttpStatus.NOT_FOUND, "User not found.");
    }
}
