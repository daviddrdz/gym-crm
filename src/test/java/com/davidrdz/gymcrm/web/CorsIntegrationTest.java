package com.davidrdz.gymcrm.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.HttpHeaders.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:cors",
        "security.cors.allowed-origins=http://localhost:3000"})
@DirtiesContext
class CorsIntegrationTest {
    private static final String ALLOWED_ORIGIN = "http://localhost:3000";
    private static final String OTHER_ORIGIN = "http://evil.example";

    @Autowired private MockMvc mockMvc;

    // --- preflight ---

    @Test
    void shouldAnswerPreflightFromAllowedOriginWithoutToken() throws Exception {
        mockMvc.perform(options("/api/v1/trainees/Jane.Doe")
                        .header(ORIGIN, ALLOWED_ORIGIN)
                        .header(ACCESS_CONTROL_REQUEST_METHOD, "PUT")
                        .header(ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN))
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_METHODS, containsString("PUT")))
                .andExpect(header().exists(ACCESS_CONTROL_ALLOW_HEADERS))
                .andExpect(header().string(ACCESS_CONTROL_MAX_AGE, "3600"));
    }

    @Test
    void shouldRejectPreflightFromOtherOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/trainees/Jane.Doe")
                        .header(ORIGIN, OTHER_ORIGIN)
                        .header(ACCESS_CONTROL_REQUEST_METHOD, "PUT"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void shouldRejectPreflightWithHeaderThatIsNotAllowed() throws Exception {
        mockMvc.perform(options("/api/v1/trainees/Jane.Doe")
                        .header(ORIGIN, ALLOWED_ORIGIN)
                        .header(ACCESS_CONTROL_REQUEST_METHOD, "PUT")
                        .header(ACCESS_CONTROL_REQUEST_HEADERS, "x-evil"))
                .andExpect(status().isForbidden());
    }

    // --- actual requests ---

    @Test
    void shouldAddCorsHeadersToAllowedRequests() throws Exception {
        mockMvc.perform(post("/api/v1/trainers")
                        .header(ORIGIN, ALLOWED_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN))
                .andExpect(header().string(ACCESS_CONTROL_EXPOSE_HEADERS, containsString("Location")))
                .andExpect(header().string(ACCESS_CONTROL_EXPOSE_HEADERS, containsString("Retry-After")));
    }

    @Test
    void shouldLetTheBrowserReadUnauthorizedResponses() throws Exception {
        mockMvc.perform(get("/api/v1/training-types").header(ORIGIN, ALLOWED_ORIGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN));
    }

    @Test
    void shouldRejectRequestsFromOtherOrigins() throws Exception {
        mockMvc.perform(get("/api/v1/training-types").header(ORIGIN, OTHER_ORIGIN))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void shouldNotAddCorsHeadersToRequestsWithoutOrigin() throws Exception {
        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }
}