package com.ticketorbit.auth.security;

import com.ticketorbit.user.entity.User;
import com.ticketorbit.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomAuthenticationProviderTest {

@Mock
private UserRepository userRepository;

@Mock
private PasswordEncoder passwordEncoder;

@InjectMocks
private CustomAuthenticationProvider authProvider;

private Authentication authentication;

@BeforeEach
void setUp() {
	authentication = new UsernamePasswordAuthenticationToken("realemail@gmail.com", "wrong_or_raw_password");
}

@Test
@DisplayName("Active user with wrong password gets BadCredentialsException")
void wrongPwdGetsBadCredentialsException() {
	// Arrange
	User activeUser = new User();
	activeUser.setEmail("realemail@gmail.com");
	activeUser.setPasswordHash("encoded_real_password2");
	activeUser.setActive(true);
	
	when(userRepository.findByEmail("realemail@gmail.com")).thenReturn(Optional.of(activeUser));
	when(passwordEncoder.matches("wrong_or_raw_password", "encoded_real_password2")).thenReturn(false);
	
	// Act & Assert
	assertThatThrownBy(() -> authProvider.authenticate(authentication))
			.isInstanceOf(BadCredentialsException.class)
			.hasMessage("Invalid credentials");
}

@Test
@DisplayName("Inactive user gets BadCredentialsException")
void inActiveUserGetsBadCredentialsException() {
	// Arrange
	User inactiveUser = new User();
	inactiveUser.setEmail("realemail@gmail.com");
	inactiveUser.setPasswordHash("encoded_real_password2");
	inactiveUser.setActive(false);
	
	when(userRepository.findByEmail("realemail@gmail.com")).thenReturn(Optional.of(inactiveUser));
	
	// Act & Assert
	assertThatThrownBy(() -> authProvider.authenticate(authentication))
			.isInstanceOf(BadCredentialsException.class)
			.hasMessage("Invalid email or password");
}
}
