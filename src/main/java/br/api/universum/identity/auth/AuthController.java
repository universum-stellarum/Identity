package br.api.universum.identity.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de autenticação: login, renovação (refresh) e logout. Só recebe a requisição e
 * delega ao {@link AuthService}.
 */
@RestController
@RequestMapping("/identity/api/v1/auth")
@Tag(name = "Autenticação", description = "Login, renovação e logout dos tokens (JWT)")
class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Faz logout",
            description = "Revoga o refresh token informado. Idempotente; o access token expira sozinho."
    )
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        auth.logout(request);
    }

    @PostMapping("/login")
    @Operation(
            summary = "Faz login",
            description = "Autentica e-mail e senha e emite um par de tokens (access token JWT + refresh token)"
    )
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @PostMapping("/refresh")
    @Operation(
            summary = "Renova o access token",
            description = "Valida o refresh token informado, revoga-o (rotação) e emite novos tokens"
    )
    public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return auth.refresh(request);
    }
}
