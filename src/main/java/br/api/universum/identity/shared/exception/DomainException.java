package br.api.universum.identity.shared.exception;

/**
 * Base de toda violação de regra lançada pelo domínio ou por um service.
 *
 * <p>Uma exceção de domínio é um resultado esperado, não uma falha: a unidade de trabalho commita o
 * que o service gravou antes de lançá-la (tentativas de login falhas, sessões revogadas).</p>
 */
abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }
}
