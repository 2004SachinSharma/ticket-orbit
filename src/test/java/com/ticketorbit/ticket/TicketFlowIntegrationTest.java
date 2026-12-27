package com.ticketorbit.ticket;

import com.ticketorbit.category.entity.Category;
import com.ticketorbit.category.repository.CategoryRepository;
import com.ticketorbit.ticket.entity.Ticket;
import com.ticketorbit.ticket.repository.TicketRepository;
import com.ticketorbit.ticket.ticket_enum.TicketStatus;
import com.ticketorbit.user.entity.Role;
import com.ticketorbit.user.entity.User;
import com.ticketorbit.user.repository.UserRepository;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,properties = "app.ratelimit.enabled=false")
@AutoConfigureTestRestTemplate
class TicketFlowIntegrationTest {

private static final String CUSTOMER_EMAIL = "xyz@gmail.com";
private static final String AGENT_EMAIL = "xyz4@gmail.com";
private static final String ADMIN_EMAIL = "xyz9@gmail.com";
private static final String FIXTURE_PASSWORD = "myTestPassword";

@Container
@ServiceConnection
static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

@Container
@ServiceConnection
static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
                                           .withExposedPorts(6379);
@Autowired
TestRestTemplate rest;
@Autowired
TicketRepository ticketRepository;
@Autowired
UserRepository userRepository;
@Autowired
CategoryRepository categoryRepository;

@MockitoBean
LettuceBasedProxyManager<byte[]> proxyManager;

@Autowired
PasswordEncoder passwordEncoder;

private Long customerId;
private Long agentId;
private String customerToken;
private String adminToken;
private String agentToken;
private Long categoryId;

@BeforeEach
void seedAndLogin() {
    User customer = setFixturePassword(CUSTOMER_EMAIL, Role.CUSTOMER);
    User agent = setFixturePassword(AGENT_EMAIL, Role.AGENT);
    setFixturePassword(ADMIN_EMAIL, Role.ADMIN);

    customerId = customer.getId();
    agentId = agent.getId();
    categoryId = categoryRepository.findAll().stream()
            .filter(category -> "Payment".equals(category.getName()))
            .map(Category::getId)
            .findFirst()
            .orElseThrow(() -> new AssertionError("Payment category was not seeded"));

    customerToken = login(CUSTOMER_EMAIL);
    agentToken = login(AGENT_EMAIL);
    adminToken = login(ADMIN_EMAIL);
}

private User setFixturePassword(String email, Role expectedRole) {
    User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new AssertionError("Seeded user was not found: " + email));
    assertThat(user.getRole()).isEqualTo(expectedRole);
    assertThat(user.isActive()).as("fixture user %s must be active", email).isTrue();
    user.setPasswordHash(passwordEncoder.encode(FIXTURE_PASSWORD));
    return userRepository.saveAndFlush(user);
}

private String login(String email) {
    ResponseEntity<Map> response = rest.postForEntity(
            "/api/v1/auth/login/public",
            Map.of("email", email, "password", FIXTURE_PASSWORD),
            Map.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).containsKey("token");
    return response.getBody().get("token").toString();
}

@Test
void fullTicketLifecycle_createAssignReplyResolveClose() {
    HttpHeaders customerHeaders = authHeaders(customerToken);
    var createBody = Map.of(
            "subject", "Payment not reflecting",
            "description", "Paid but ticket still shows pending",
            "categoryId", categoryId,
            "priority", "HIGH"
    );
    ResponseEntity<Map> createResp = rest.exchange(
            "/api/v1/tickets", HttpMethod.POST,
            new HttpEntity<>(createBody, customerHeaders), Map.class);
    
    assertThat(createResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(createResp.getBody()).isNotNull();
    Long ticketId = Long.valueOf(createResp.getBody().get("id").toString());
    
    Ticket afterCreate = ticketRepository.findById(ticketId).orElseThrow();
    assertThat(afterCreate.getStatus()).isEqualTo(TicketStatus.OPEN);
    assertThat(afterCreate.getCreatedBy().getId()).isEqualTo(customerId);
    assertThat(afterCreate.getAssignedTo()).isNull();
    
    HttpHeaders adminHeaders = authHeaders(adminToken);
    ResponseEntity<Map> assignResp = rest.exchange(
            "/api/v1/tickets/" + ticketId + "/assign", HttpMethod.PATCH,
            new HttpEntity<>(Map.of("agentId", agentId), adminHeaders), Map.class);
    assertThat(assignResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(assignResp.getBody()).containsEntry("status", "ASSIGNED");
    
    Ticket afterAssign = ticketRepository.findById(ticketId).orElseThrow();
    assertThat(afterAssign.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
    assertThat(afterAssign.getAssignedTo().getId()).isEqualTo(agentId);
    
    HttpHeaders agentHeaders = authHeaders(agentToken);
    ResponseEntity<Map> replyResp = rest.exchange(
            "/api/v1/tickets/" + ticketId + "/messages", HttpMethod.POST,
            new HttpEntity<>(Map.of("body", "Looking into it", "type", "PUBLIC"), agentHeaders),
            Map.class);
    assertThat(replyResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(replyResp.getBody()).containsEntry("body", "Looking into it");
    
    ResponseEntity<Map> inProgressResp = rest.exchange(
            "/api/v1/tickets/" + ticketId + "/status", HttpMethod.PATCH,
            new HttpEntity<>(Map.of("status", "IN_PROGRESS"), agentHeaders), Map.class);
    assertThat(inProgressResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(inProgressResp.getBody()).containsEntry("status", "IN_PROGRESS");
    
    ResponseEntity<Map> resolveResp = rest.exchange(
            "/api/v1/tickets/" + ticketId + "/status", HttpMethod.PATCH,
            new HttpEntity<>(Map.of("status", "RESOLVED"), agentHeaders), Map.class);
    assertThat(resolveResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resolveResp.getBody()).containsEntry("status", "RESOLVED");
    
    Ticket afterResolve = ticketRepository.findById(ticketId).orElseThrow();
    assertThat(afterResolve.getStatus()).isEqualTo(TicketStatus.RESOLVED);
    assertThat(afterResolve.getResolvedAt()).isNotNull();
    
    ResponseEntity<Map> closeResp = rest.exchange(
            "/api/v1/tickets/" + ticketId + "/close", HttpMethod.POST,
            new HttpEntity<>(null, customerHeaders), Map.class);
    assertThat(closeResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(closeResp.getBody()).containsEntry("status", "CLOSED");
    
    Ticket afterClose = ticketRepository.findById(ticketId).orElseThrow();
    assertThat(afterClose.getStatus()).isEqualTo(TicketStatus.CLOSED);
    assertThat(afterClose.getClosedAt()).isNotNull();
}

private HttpHeaders authHeaders(String token) {
    HttpHeaders h = new HttpHeaders();
    h.setBearerAuth(token);
    return h;
}

}