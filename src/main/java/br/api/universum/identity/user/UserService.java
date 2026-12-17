package br.api.universum.identity.user;

import br.api.universum.identity.shared.exception.BusinessException;
import br.api.universum.identity.shared.exception.EmailAlreadyInUseException;
import br.api.universum.identity.shared.exception.UserNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Cadastro, consulta, alteração e remoção de usuários.
 */
@Service
class UserService {

    /**
     * Campos pelos quais a listagem pode ser ordenada; os demais (ex.: password) ficam de fora.
     */
    public static final List<String> SORTABLE_FIELDS = List.of(
            "name",
            "email",
            "createdAt",
            "updatedAt"
    );

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Cadastra um usuário comum, com o papel padrão.
     */
    @Transactional
    public UserResponse register(RegisterUserRequest request) {
        if (users.existsByEmail(request.email())) {
            throw new EmailAlreadyInUseException();
        }
        User user = User.register(
                request.email(),
                passwordEncoder.encode(request.password()),
                request.name()
        );
        return UserResponse.from(users.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return UserResponse.from(findUser(id));
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> list(Pageable pageable) {
        requireSortableFields(pageable.getSort());

        return users.findAll(pageable)
                .map(UserResponse::from);
    }

    /**
     * Altera e-mail, nome e papéis (roles) de qualquer usuário.
     */
    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request) {
        User user = findUser(id);
        changeEmail(user, request.email());
        user.rename(request.name());
        user.changeRoles(request.roles());

        return UserResponse.from(users.save(user));
    }

    /**
     * Altera o e-mail e o nome do usuário autenticado. Os papéis (roles) nunca mudam aqui.
     * O id vem do token, não do corpo da requisição.
     */
    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = findUser(userId);
        changeEmail(user, request.email());
        user.rename(request.name());

        return UserResponse.from(users.save(user));
    }

    @Transactional
    public void delete(UUID id) {
        users.delete(findUser(id));
    }

    private User findUser(UUID id) {
        return users.findById(id).orElseThrow(UserNotFoundException::new);
    }

    private void changeEmail(User user, String email) {
        if (!email.equals(user.getEmail())) {
            if (users.existsByEmail(email)) {
                throw new EmailAlreadyInUseException();
            }
            user.changeEmail(email);
        }
    }

    private static void requireSortableFields(Sort sort) {
        for (Sort.Order order : sort) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new BusinessException("Cannot sort users by '%s'. Allowed fields: %s."
                        .formatted(order.getProperty(), String.join(", ", SORTABLE_FIELDS)));
            }
        }
    }
}
