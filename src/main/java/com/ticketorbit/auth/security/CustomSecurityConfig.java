package com.ticketorbit.auth.security;

import com.ticketorbit.auth.exception.SecurityErrorHandler;
import com.ticketorbit.ratelimiter.RateLimitingFilter;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.password.HaveIBeenPwnedRestApiPasswordChecker;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class CustomSecurityConfig {

private final RateLimitingFilter rateLimitingFilter;

@Bean
SecurityFilterChain SecurityFilterChain(HttpSecurity http,
                                        JwtUtil jwtUtil,
                                        SecurityErrorHandler errorHandler) throws Exception {
	
	http.csrf(csrf -> csrf.disable())
//		.cors(Customizer.withDefaults())
			.sessionManagement(sessionManagement -> sessionManagement.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.exceptionHandling(e ->
					                   e.authenticationEntryPoint(errorHandler)//401
							                   .accessDeniedHandler(errorHandler))//403
			.authorizeHttpRequests(authorizeRequests -> authorizeRequests
					                                            .requestMatchers("/api/v1/admin/**").hasAuthority("ROLE_ADMIN")
					                                            .requestMatchers(
							                                            "/api/v1/auth/register/public",
							                                            "/api/v1/auth/test/public",
							                                            "/api/v1/auth/login/public").permitAll()
					                                            .requestMatchers("/v3/api-docs/**",
							                                            "/v3/api-docs.yaml",
							                                            "/swagger-ui/**",
							                                            "/swagger-ui.html").permitAll()
					                                            .requestMatchers("/actuator/health").permitAll()
					                                            .anyRequest().authenticated())
			.addFilterBefore(new JwtTokenValidatorFilter(jwtUtil, errorHandler), UsernamePasswordAuthenticationFilter.class)
	        .addFilterBefore(rateLimitingFilter, UsernamePasswordAuthenticationFilter.class);
	
	return http.build();
}


@Bean
CompromisedPasswordChecker compromisedPasswordChecker() {
	return new HaveIBeenPwnedRestApiPasswordChecker();
}

@Bean
PasswordEncoder passwordEncoder() {
	return new BCryptPasswordEncoder();
}

@Bean
AuthenticationManager authenticationManager(AuthenticationProvider authenticationProvider) throws Exception {
	
	return new ProviderManager(authenticationProvider);
}

}
