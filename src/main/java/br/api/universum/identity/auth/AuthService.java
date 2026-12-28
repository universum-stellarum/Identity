package br.api.universum.identity.auth;

import br.api.universum.identity.security.AccessTokenIssuer;
import br.api.universum.identity.security.AccessTokenIssuer.AccessToken;
import br.api.universum.identity.shared.exception.ApiException;
import br.api.universum.identity.shared.exception.InvalidCredentialsException;
import br.api.universum.identity.shared.exception.InvalidRefreshTokenException;
import br.api.universum.identity.shared.exception.UserBlockedException;
import br.api.universum.identity.user.User;
import br.api.universum.identity.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Login, renovação (refresh) e logout.
 */
@Service
public class AuthService {

    static final Duration REFRESH_TOKEN_VALIDITY = Duration.ofDays(7);

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final TokenHasher tokenHasher;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final AccessTokenIssuer accessTokens;
    private final Clock clock;

    public AuthService(
            UserRepository users,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            TokenHasher tokenHasher,
            RefreshTokenGenerator refreshTokenGenerator,
            AccessTokenIssuer accessTokens,
            Clock clock
    ) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.tokenHasher = tokenHasher;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.accessTokens = accessTokens;
        this.clock = clock;
    }

    /**
     * Autentica e-mail e senha e abre uma nova sessão. Um novo login revoga os refresh tokens
     * anteriores do usuário (sessão única). Senhas erradas demais bloqueiam a conta.
     */
    // noRollbackFor: uma tentativa falha precisa manter o contador de tentativas,
    // mesmo com a exceção lançada em seguida.
    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse login(LoginRequest request) {
        User user = verifyCredentials(request.email(), request.password());
        refreshTokens.revokeAllByUserId(user.getId());
        return openSession(user);
    }

    /**
     * Troca um refresh token válido por um novo par de tokens e revoga o token usado (rotação).
     * Apresentar um token que já foi rotacionado revoga todas as sessões do usuário.
     */
    // noRollbackFor: a revogação de todas as sessões em caso de reuso precisa ser persistida,
    // mesmo com a InvalidRefreshTokenException lançada em seguida.
    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse refresh(RefreshTokenRequest request) {
        RefreshToken current = refreshTokens.findByTokenHashForUpdate(tokenHasher.hash(request.refreshToken()))
                .orElseThrow(InvalidRefreshTokenException::new);

        if (current.isRevoked()) {
            // Um refresh token já rotacionado voltou a ser apresentado: provável roubo.
            // Encerra todas as sessões do usuário, e o cliente precisa fazer login de novo.
            log.warn("[REFRESH] Reuso de refresh token revogado. Sessões do usuário {} encerradas",current.getUserId());

            refreshTokens.revokeAllByUserId(current.getUserId());
            throw new InvalidRefreshTokenException();
        }

        Instant now = clock.instant();

        if (current.isExpired(now)) {
            throw new InvalidRefreshTokenException();
        }
        // Usuário removido com a sessão ainda aberta: para o cliente, é só um token que não vale mais.
        User user = users.findById(current.getUserId()).orElseThrow(InvalidRefreshTokenException::new);

        current.revoke();

        refreshTokens.save(current);

        if (user.isLocked(now)) {
            throw new UserBlockedException();
        }
        return openSession(user);
    }

    /**
     * Revoga o refresh token informado. Idempotente: um token desconhecido ou já revogado é ignorado.
     * O access token não é revogado; ele expira sozinho.
     */
    @Transactional
    public void logout(RefreshTokenRequest request) {
        refreshTokens.findByTokenHashForUpdate(tokenHasher.hash(request.refreshToken()))
                .ifPresent(token -> {
                    token.revoke();
                    refreshTokens.save(token);
                });
    }

    private User verifyCredentials(String email, String rawPassword) {
        log.info("[LOGIN] Login attempt started for email: '{}'", email);

        User user = users.findByEmail(email).orElseThrow(() -> {
            log.warn("[LOGIN] Login failed: email '{}' is not registered in the system", email);
            return new InvalidCredentialsException();
        });

        Instant now = clock.instant();

        if (user.isLocked(now)) {
            log.warn("[LOGIN] Login failed: account '{}' is temporarily locked until {}",
                    email, user.getLockExpiredAt());
            throw new UserBlockedException();
        }

        if (passwordEncoder.matches(rawPassword, user.getPassword())) {
            log.info("[LOGIN] Login succeeded for user: '{}' (ID: {})", email, user.getId());
            user.registerSuccessfulLogin();
            return users.save(user);
        }

        user.registerFailedLogin(now);
        users.save(user);

        if (user.isLocked(now)) {
            log.error("[LOGIN] Login failed: incorrect password for email '{}'. "
                    + "Attempt limit reached! Account temporarily LOCKED until {}", email, user.getLockExpiredAt());
            throw new UserBlockedException();
        }

        log.warn("[LOGIN] Login failed: incorrect password for email '{}'. Consecutive failed attempts: {}/{}",
                email, user.getFailedAttempts(), User.MAX_FAILED_ATTEMPTS);
        throw new InvalidCredentialsException();
    }

    /**
     * Emite o access token e grava um novo refresh token. Roda dentro da transação de quem chama.
     */
    private TokenResponse openSession(User user) {
        AccessToken accessToken = accessTokens.issue(user);
        String refreshToken = refreshTokenGenerator.generate();

        // O banco guarda só o hash; o valor entregue ao cliente nunca é persistido.
        refreshTokens.save(RefreshToken.issue(
                tokenHasher.hash(refreshToken),
                user.getId(),
                clock.instant(),
                REFRESH_TOKEN_VALIDITY
        ));

        return TokenResponse.bearer(
                accessToken.value(),
                refreshToken,
                accessToken.expiresInSeconds()
        );
    }
}
