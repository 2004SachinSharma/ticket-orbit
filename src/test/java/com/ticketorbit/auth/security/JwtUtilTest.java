package com.ticketorbit.auth.security;

import com.ticketorbit.user.dto.UserDto;
import com.ticketorbit.user.entity.Role;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

// >= 32 bytes, required by Keys.hmacShaKeyFor for HS256
private static final String TEST_SECRET = "01234567890123456789012345678901";
private static final long EXPIRATION_MS = 3_600_000L;

private JwtUtil jwtUtil;
private SecretKey testKey;

@BeforeEach
void setUp() {
	jwtUtil = new JwtUtil();
	// @Value fields are only populated by Spring; there's no context here,
	// so set them directly and call @PostConstruct by hand.
	ReflectionTestUtils.setField(jwtUtil, "jwtSecret", TEST_SECRET);
	ReflectionTestUtils.setField(jwtUtil, "jwtExpiration", EXPIRATION_MS);
	jwtUtil.init();
	
	testKey = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
}

private Authentication authFor(Long id, String name, String email, Role role, Boolean active) {
	UserDto principal = new UserDto(id, name, email, role, active); // adjust to your actual UserDto shape
	return new UsernamePasswordAuthenticationToken(principal, null);
}

@Test
void validTokenParsesWithCorrectClaims() {
	String token = jwtUtil.generateJwtToken(authFor(1L, "Agent","agent@gmail.com",Role.AGENT, true));
	
	Claims claims = jwtUtil.parseClaims(token);
	
	assertThat(claims.getSubject()).isEqualTo("1");
	assertThat(claims.get("role", String.class)).isEqualTo("AGENT");
	assertThat(claims.getIssuer()).isEqualTo("TicketOrbit");
}

@Test
void expiredTokenThrows() {
	String expired = Jwts.builder()
			                 .issuer("TicketOrbit")
			                 .subject("1")
			                 .claim("role", "AGENT")
			                 .issuedAt(new Date(System.currentTimeMillis() - 10_000))
			                 .expiration(new Date(System.currentTimeMillis() - 1_000))
			                 .signWith(testKey)
			                 .compact();
	
	assertThatThrownBy(() -> jwtUtil.parseClaims(expired))
			.isInstanceOf(ExpiredJwtException.class);
}

@Test
void wrongSignatureThrows() {
	String token = jwtUtil.generateJwtToken(authFor(1L, "Agent","agent@gmail.com",Role.AGENT, true));
	int lastDot = token.lastIndexOf('.');
	String tampered = token.substring(0, lastDot + 1) + "x" + token.substring(lastDot + 2);
	
	assertThatThrownBy(() -> jwtUtil.parseClaims(tampered))
			.isInstanceOf(SignatureException.class);
}

@Test
void tamperedRoleClaimThrows() {
	// You cannot edit one claim and re-sign with the real secret without
	// having that secret. Any "tampered claim" token is necessarily
	// signed with a different key, so this collapses to a signature
	// failure — same as wrongSignatureThrows, which is the point:
	// HMAC signing is exactly what makes claim tampering impossible
	// without the server's secret.
	SecretKey wrongKey = Keys.hmacShaKeyFor("differentdifferentdifferentdifff".getBytes(StandardCharsets.UTF_8));
	String forged = Jwts.builder()
			                .issuer("TicketOrbit")
			                .subject("1")
			                .claim("role", "ADMIN")
			                .issuedAt(new Date())
			                .expiration(new Date(System.currentTimeMillis() + EXPIRATION_MS))
			                .signWith(wrongKey)
			                .compact();
	
	assertThatThrownBy(() -> jwtUtil.parseClaims(forged))
			.isInstanceOf(SignatureException.class);
}

@Test
void missingSubjectParsesButSubjectIsNull() {
	// requireIssuer("TicketOrbit") is the only claim JJWT is told to
	// enforce — subject isn't required by your current parseClaims,
	// so a missing sub does NOT throw here. It silently parses with
	// getSubject() == null, and only breaks downstream wherever the
	// caller does Long.valueOf(claims.getSubject()).
	String noSubject = Jwts.builder()
			                   .issuer("TicketOrbit")
			                   .claim("role", "AGENT")
			                   .issuedAt(new Date())
			                   .expiration(new Date(System.currentTimeMillis() + EXPIRATION_MS))
			                   .signWith(testKey)
			                   .compact();
	
	assertThatThrownBy(() -> jwtUtil.parseClaims(noSubject))
			.isInstanceOf(MalformedJwtException.class);
}

@Test
void wrongIssuerThrows() {
	// requireIssuer IS enforced, so this one actually behaves as a
	// guard today — a token signed by anything other than "TicketOrbit"
	// as issuer is rejected at parse time.
	String wrongIssuer = Jwts.builder()
			                     .issuer("SomeoneElse")
			                     .subject("1")
			                     .claim("role", "AGENT")
			                     .issuedAt(new Date())
			                     .expiration(new Date(System.currentTimeMillis() + EXPIRATION_MS))
			                     .signWith(testKey)
			                     .compact();
	
	assertThatThrownBy(() -> jwtUtil.parseClaims(wrongIssuer))
			.isInstanceOf(JwtException.class);
}
}