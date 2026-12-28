package com.ticketorbit.ticket.controller;

import com.ticketorbit.auth.exception.ResourceNotFoundException;
import com.ticketorbit.ticket.dto.AssignTicketRequestDto;
import com.ticketorbit.ticket.service.TicketService;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import jdk.jfr.Description;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TicketController.class)
@TestPropertySource(properties = "app.ratelimit.enabled=false")
class TicketControllerTest {

@MockitoBean
TicketService ticketService;

@MockitoBean
LettuceBasedProxyManager<byte[]> proxyManager;

@Autowired
MockMvc mockMvc;

@Autowired
ObjectMapper objectMapper;

@Test
@WithMockUser(authorities = "ROLE_CUSTOMER")
@Description("This test should return json as response with 400 BadRequest." +
		             "Through this test, the validation error is being tested up")
void agentIdNullGetsFailReturns400BadRequest() throws Exception {
	
	Long ticketId = 1L;
	
	AssignTicketRequestDto dto = new AssignTicketRequestDto(null);
	
	mockMvc.perform(
					patch("/api/v1/tickets/{ticketId}/assign", ticketId)
							.contentType(MediaType.APPLICATION_JSON)
							.with(csrf())
							.content(objectMapper.writeValueAsString(dto))
			)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fieldErrors").exists())
			.andExpect(jsonPath("$.status").value(400))
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	
}

@Test
@WithMockUser(authorities = "ROLE_CUSTOMER")
void nonExistingTicketWithTicketIdGetsResourceNotFoundException() throws Exception {
	Long ticketId = 45L;
	
	when(ticketService.getTicketById(ticketId)).thenThrow(new ResourceNotFoundException("Ticket Not Found"));
	
	mockMvc.perform(
			get("/api/v1/tickets/{ticketId}", ticketId)
					.contentType(MediaType.APPLICATION_JSON)
	).andExpect(status().isNotFound());
}

}