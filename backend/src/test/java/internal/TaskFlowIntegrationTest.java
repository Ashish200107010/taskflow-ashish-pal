package internal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end smoke tests: HTTP + security + JPA against an in-memory H2 database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskFlowIntegrationTest {

    /** Only used when {@code JWT_SECRET} env is unset for local testing; not a production secret. */
    private static final String TEST_JWT_FALLBACK = "test-jwt-secret-minimum-32-characters-long";

    @DynamicPropertySource
    static void jwtSecretForTests(DynamicPropertyRegistry registry) {
        String value = Optional.ofNullable(System.getenv("JWT_SECRET"))
                .filter(s -> s.length() >= 32)
                .orElse(TEST_JWT_FALLBACK);
        registry.add("app.jwt.secret", () -> value);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("GET /api/health returns UP without authentication")
    void health_isPublic() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("taskflow"));
    }

    @Test
    @DisplayName("GET /api/projects without token returns 401 with structured error body")
    void projects_requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_NOT_AUTHENTICATED"));
    }

    @Test
    @DisplayName("POST /api/auth/register returns access token and tokenType Bearer")
    void register_returnsJwt() throws Exception {
        String body = """
                {"name":"Integration User","email":"int-test@example.com","password":"password12"}
                """;
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        String token = json.get("accessToken").asText();
        mockMvc.perform(get("/api/projects")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.limit").value(20))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("GET /api/projects/{id}/stats returns counts structure after project exists")
    void projectStats_returnsAggregates() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Stats User\",\"email\":\"stats@example.com\",\"password\":\"password12\"}"))
                .andExpect(status().isOk());

        String loginBody = "{\"email\":\"stats@example.com\",\"password\":\"password12\"}";
        String loginResp = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String token = objectMapper.readTree(loginResp).get("accessToken").asText();

        String projectBody = "{\"name\":\"P1\",\"description\":\"d\"}";
        String projectResp = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectBody))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String projectId = objectMapper.readTree(projectResp).get("id").asText();

        mockMvc.perform(get("/api/projects/" + projectId + "/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(projectId))
                .andExpect(jsonPath("$.taskCountByStatus").isMap())
                .andExpect(jsonPath("$.taskCountByAssignee").isArray());
    }
}
