package edu.itc.shop.security;

import edu.itc.shop.config.JwtConfig;
import edu.itc.shop.config.SecurityProps;
import edu.itc.shop.web.dto.TokenResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Issues HS256 access tokens: iss, sub, iat, exp = iat + ttl, jti and the roles of the authenticated user. */
@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final SecurityProps props;
    private final Clock clock = Clock.systemUTC();

    public TokenService(JwtEncoder encoder, SecurityProps props) {
        this.encoder = encoder;
        this.props = props;
    }

    public TokenResponse issue(Authentication auth) {
        Instant now = Instant.now(clock);
        // only roles go into the token; Spring Security 7 also adds factor authorities such as
        // FACTOR_PASSWORD to a password login, which are not roles and must not be replayed later
        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .sorted()
                .toList();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject(auth.getName())
                .issuedAt(now)
                .expiresAt(now.plus(props.accessTokenTtl()))
                .id(UUID.randomUUID().toString())
                .claim("roles", roles)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", props.accessTokenTtl().toSeconds());
    }
}
