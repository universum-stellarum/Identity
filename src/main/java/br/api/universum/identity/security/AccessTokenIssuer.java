package br.api.universum.identity.security;

import br.api.universum.identity.user.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Monta e assina o access token (JWT RS256). Claims: {@code iss}, {@code aud}, {@code sub} (id do
 * usuário), {@code iat}, {@code exp}, {@code email}, {@code name} e {@code scope} (roles).
 */
@Component
public class AccessTokenIssuer {

    /**
     * Validade do access token: 15 minutos.
     */
    public static final long EXPIRES_IN_SECONDS = 900;

    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final String issuer;
    private final String audience;

    public AccessTokenIssuer(
            JwtEncoder jwtEncoder,
            Clock clock,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.audience}") String audience
    ) {
        this.jwtEncoder = jwtEncoder;
        this.clock = clock;
        this.issuer = issuer;
        this.audience = audience;
    }

    public AccessToken issue(User user) {
        Instant now = clock.instant();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .audience(List.of(audience))
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(EXPIRES_IN_SECONDS))
                .claim("email", user.getEmail())
                .claim("name", user.getName())
                .claim("scope", user.getRoles())
                .build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
        return new AccessToken(
                token,
                EXPIRES_IN_SECONDS
        );
    }

    /**
     * @param value            o JWT assinado, pronto para ir no header {@code Authorization: Bearer}
     * @param expiresInSeconds quantos segundos o token vale a partir da emissão
     */
    public record AccessToken(
            String value,
            long expiresInSeconds
    ) {
    }
}
