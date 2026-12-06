package fr.carte.back.security;

import java.time.Instant;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import fr.carte.back.dto.TokenDto;

@Service
public class TokenService {

	static final String CLAIM_ROLES = "roles";

	private final JwtEncoder encoder;
	private final SecurityProperties props;

	public TokenService(JwtEncoder encoder, SecurityProperties props) {
		this.encoder = encoder;
		this.props = props;
	}

	public TokenDto issue(Authentication authentication) {
		Instant now = Instant.now();
		List<String> roles = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
				.map(a -> a.startsWith("ROLE_") ? a.substring(5) : a).toList();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(authentication.getName())
				.issuedAt(now)
				.expiresAt(now.plus(props.jwtTtl()))
				.claim(CLAIM_ROLES, roles)
				.build();
		String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
		return new TokenDto(token, "Bearer", props.jwtTtl().toSeconds());
	}
}
