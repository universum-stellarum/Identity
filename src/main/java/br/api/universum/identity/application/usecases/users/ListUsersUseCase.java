package br.api.universum.identity.application.usecases.users;

import br.api.universum.identity.application.abstractions.UserRepository;
import br.api.universum.identity.application.usecases.users.response.UserResponse;
import br.api.universum.identity.domain.exception.BusinessException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Lista os usuários, paginado. */
@Service
public class ListUsersUseCase {

    /** Campos pelos quais a listagem pode ser ordenada; os demais (ex.: password) ficam de fora. */
    public static final List<String> SORTABLE_FIELDS = List.of("name", "email", "createdAt", "updatedAt");

    private final UserRepository users;

    public ListUsersUseCase(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> execute(Pageable pageable) {
        requireSortableFields(pageable.getSort());
        return users.findAll(pageable)
                .map(UserResponse::from);
    }

    private static void requireSortableFields(Sort sort) {
        for (Sort.Order order : sort) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new BusinessException("Cannot sort users by '%s'. Allowed fields: %s."
                        .formatted(
                                order.getProperty(),
                                String.join(", ", SORTABLE_FIELDS)
                        )
                );
            }
        }
    }
}
