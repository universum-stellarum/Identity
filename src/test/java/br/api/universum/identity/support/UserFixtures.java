package br.api.universum.identity.support;

import br.api.universum.identity.domain.model.User;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

/**
 * Monta usuários em estados que o domínio só alcança com o tempo ou com o banco (id gerado, conta
 * bloqueada), usando a API pública da entidade. Assim o {@link User} não precisa de um construtor
 * público só para os testes.
 */
public final class UserFixtures {

    public static final String EMAIL = "john@universum.api.br";
    public static final String NAME = "John";
    public static final String PASSWORD = "encoded";

    private UserFixtures() {
    }

    /** Usuário comum, com o id que o banco atribuiria no primeiro save. */
    public static User user(UUID id) {
        return user(id, EMAIL, NAME);
    }

    public static User user(UUID id, String email, String name) {
        User user = User.register(email, PASSWORD, name);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static User admin(UUID id) {
        User user = user(id);
        user.changeRoles("ROLE_ADMIN");
        return user;
    }

    /** Usuário bloqueado por excesso de tentativas, com o bloqueio expirando em {@code until}. */
    public static User lockedUntil(UUID id, Instant until) {
        User user = user(id);
        Instant lockedAt = until.minus(User.LOCK_DURATION);
        for (int i = 0; i < User.MAX_FAILED_ATTEMPTS; i++) {
            user.registerFailedLogin(lockedAt);
        }
        return user;
    }
}
