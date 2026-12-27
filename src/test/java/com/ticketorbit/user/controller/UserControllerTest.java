package com.ticketorbit.user.controller;

import com.ticketorbit.auth.exception.SecurityErrorHandler;
import com.ticketorbit.auth.security.CustomSecurityConfig;
import com.ticketorbit.auth.security.JwtUtil;
import com.ticketorbit.user.service.UserService;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({CustomSecurityConfig.class, SecurityErrorHandler.class})
@TestPropertySource(properties = "app.ratelimit.enabled=false")
public class UserControllerTest {

@Autowired
MockMvc mockMvc;

@MockitoBean
UserService userService;

@MockitoBean
JwtUtil jwtUtil;

@MockitoBean
AuthenticationProvider authenticationProvider;

@MockitoBean
LettuceBasedProxyManager<byte[]> proxyManager;

@Test
@WithMockUser(roles = "CUSTOMER")
void customerHittingAdminEndpointGives403() throws Exception {
	mockMvc.perform(get("/api/v1/admin/users").param("role", "AGENT"))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
			.andExpect(jsonPath("$.message").value("You don't have permission"));
}
}