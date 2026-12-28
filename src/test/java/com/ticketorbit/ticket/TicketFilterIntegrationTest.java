package com.ticketorbit.ticket;

import com.ticketorbit.category.entity.Category;
import com.ticketorbit.category.repository.CategoryRepository;
import com.ticketorbit.user.entity.User;
import com.ticketorbit.user.repository.UserRepository;
import com.ticketorbit.ticket.repository.TicketRepository;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
                properties = "app.ratelimit.enabled=false")
@AutoConfigureTestRestTemplate
class TicketFilterIntegrationTest {

    private static final String CUSTOMER_A_EMAIL = "xyz@gmail.com";
    private static final String CUSTOMER_B_EMAIL = "xyz1@gmail.com";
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

    @Autowired
    PasswordEncoder passwordEncoder;

    @MockitoBean
    LettuceBasedProxyManager<byte[]> proxyManager;

    private HttpHeaders customerAHeaders;
    private Long customerBTicketId;
    private List<Long> customerATicketIds;

    @BeforeEach
    void setUp() {
        ticketRepository.deleteAll();

        setFixturePassword(CUSTOMER_A_EMAIL);
        setFixturePassword(CUSTOMER_B_EMAIL);
        setFixturePassword(AGENT_EMAIL);
        setFixturePassword(ADMIN_EMAIL);

        customerAHeaders = authHeaders(login(CUSTOMER_A_EMAIL));
        HttpHeaders customerBHeaders = authHeaders(login(CUSTOMER_B_EMAIL));
        HttpHeaders adminHeaders = authHeaders(login(ADMIN_EMAIL));

        Long categoryId = categoryRepository.findAll().stream()
                .filter(category -> "Payment".equals(category.getName()))
                .map(Category::getId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Payment category was not seeded"));
        Long agentId = userRepository.findByEmail(AGENT_EMAIL)
                .orElseThrow(() -> new AssertionError("Seeded agent was not found"))
                .getId();

        customerATicketIds = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            customerATicketIds.add(createTicket(customerAHeaders, categoryId, "Customer A ticket " + i));
        }

        ResponseEntity<Map> assignmentResponse = rest.exchange(
                "/api/v1/tickets/" + customerATicketIds.getFirst() + "/assign",
                HttpMethod.PATCH,
                new HttpEntity<>(Map.of("agentId", agentId), adminHeaders),
                Map.class);
        assertThat(assignmentResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(assignmentResponse.getBody()).containsEntry("status", "ASSIGNED");

        customerBTicketId = createTicket(customerBHeaders, categoryId, "Customer B private ticket");
    }

    @Test
    void getTickets_statusFilterAndPageSize_respected() {
        ResponseEntity<Map> response = rest.exchange(
                "/api/v1/tickets?status=OPEN&pageSize=5",
                HttpMethod.GET,
                new HttpEntity<>(customerAHeaders),
                Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        List<Map<String, Object>> content = ticketContent(response);

        assertThat(content).hasSize(5);
        assertThat(content).allSatisfy(ticket -> assertThat(ticket.get("status")).isEqualTo("OPEN"));
        assertThat(((Number) response.getBody().get("pageSize")).intValue()).isEqualTo(5);
        assertThat(((Number) response.getBody().get("totalElements")).longValue()).isEqualTo(6L);
    }

    @Test
    void getTickets_customerOnlySeesOwnTickets() {
        ResponseEntity<Map> response = rest.exchange(
                "/api/v1/tickets?pageSize=50",
                HttpMethod.GET,
                new HttpEntity<>(customerAHeaders),
                Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Long> returnedTicketIds = ticketContent(response).stream()
                .map(ticket -> ((Number) ticket.get("id")).longValue())
                .toList();

        assertThat(returnedTicketIds).containsExactlyInAnyOrderElementsOf(customerATicketIds);
        assertThat(returnedTicketIds).doesNotContain(customerBTicketId);
    }

    private void setFixturePassword(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AssertionError("Seeded user was not found: " + email));
        assertThat(user.isActive()).as("fixture user %s must be active", email).isTrue();
        user.setPasswordHash(passwordEncoder.encode(FIXTURE_PASSWORD));
        userRepository.saveAndFlush(user);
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

    private Long createTicket(HttpHeaders headers, Long categoryId, String subject) {
        ResponseEntity<Map> response = rest.exchange(
                "/api/v1/tickets",
                HttpMethod.POST,
                new HttpEntity<>(Map.of(
                        "subject", subject,
                        "description", "Integration test ticket description",
                        "categoryId", categoryId,
                        "priority", "HIGH"), headers),
                Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).containsKey("id");
        return ((Number) response.getBody().get("id")).longValue();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> ticketContent(ResponseEntity<Map> response) {
        assertThat(response.getBody()).containsKey("content");
        return (List<Map<String, Object>>) response.getBody().get("content");
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }
}