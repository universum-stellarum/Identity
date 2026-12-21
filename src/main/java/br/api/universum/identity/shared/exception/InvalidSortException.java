package br.api.universum.identity.shared.exception;

import org.springframework.http.HttpStatus;

import java.util.Collection;

/** A listagem pediu ordenação por um campo que não está liberado. Responde 400. */
public class InvalidSortException extends ApiException {

    public InvalidSortException(String property, Collection<String> allowed) {
        super(HttpStatus.BAD_REQUEST, "Cannot sort users by '%s'. Allowed fields: %s."
                .formatted(property, String.join(", ", allowed)));
    }
}
