package br.api.universum.identity.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Base das exceções que viram resposta HTTP. Cada subclasse fixa o status e a mensagem.
 *
 * <p>É um resultado esperado, não uma falha: a unidade de trabalho commita o que o service gravou
 * antes de lançá-la (tentativas de login falhas, sessões revogadas).</p>
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
