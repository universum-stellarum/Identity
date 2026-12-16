package br.api.universum.identity.shared.exception;

/** Indica que o usuário solicitado não existe. */
public class UserNotFoundException extends ResourceNotFoundException {

    public UserNotFoundException() {
        super("User not found.");
    }
}
