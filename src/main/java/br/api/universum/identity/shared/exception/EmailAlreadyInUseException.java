package br.api.universum.identity.shared.exception;

import org.springframework.http.HttpStatus;

/** O e-mail informado já está cadastrado para outro usuário. Responde 409. */
public class EmailAlreadyInUseException extends ApiException {

    public EmailAlreadyInUseException() {
        super(HttpStatus.CONFLICT, "Email is already in use.");
    }
}
