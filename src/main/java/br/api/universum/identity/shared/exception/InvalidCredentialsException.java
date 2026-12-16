package br.api.universum.identity.shared.exception;

/** Indica que o e-mail ou a senha informados no login são inválidos. */
public class InvalidCredentialsException extends BusinessException {

    public InvalidCredentialsException() {
        super("Invalid credentials.");
    }
}
