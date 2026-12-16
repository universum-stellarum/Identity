package br.api.universum.identity.user;

import br.api.universum.identity.shared.CurrentUserId;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/identity/api/v1/users")
@Tag(name = "Usuários", description = "Cadastro, consulta, alteração e remoção de usuários")
class UserController {

    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Cadastra um novo usuário",
            description = "Cria um usuário comum. Exige autenticação JWT."
    )
    public UserResponse register(@Valid @RequestBody RegisterUserRequest request) {
        return users.register(request);
    }

    @GetMapping("/me")
    @Operation(
            summary = "Dados do usuário autenticado",
            description = "Retorna os dados do usuário identificado pelo JWT."
    )
    public UserResponse me(@CurrentUserId UUID userId) {
        return users.get(userId);
    }

    @GetMapping
    @Operation(
            summary = "Lista os usuários",
            description = "Retorna uma página com os usuários cadastrados. Exige autenticação JWT. "
                    + "Ordenação (sort) no formato campo,asc|desc, por name, email, createdAt ou updatedAt; "
                    + "padrão: name,asc."
    )
    public Page<UserResponse> listAll(@ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return users.list(pageable);
    }

    @PutMapping("/me")
    @Operation(summary = "Atualiza o próprio perfil", description = "Altera nome e e-mail, sem mudar os papéis (roles).")
    public UserResponse updateProfile(@CurrentUserId UUID userId,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return users.updateProfile(userId, request);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Busca um usuário pelo id",
            description = "Retorna os dados de um usuário pelo id."
    )
    public UserResponse getById(@PathVariable UUID id) {
        return users.get(id);
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Atualiza um usuário",
            description = "Altera e-mail, nome e papéis (roles) de um usuário existente."
    )
    public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
        return users.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Remove um usuário",
            description = "Remove definitivamente o registro do usuário pelo id."
    )
    public void delete(@PathVariable UUID id) {
        users.delete(id);
    }
}
