package com.davidrdz.gymcrm.web;

import com.davidrdz.gymcrm.web.filter.TransactionIdFilter;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:api")
@DirtiesContext
class ApiIntegrationTest {
    @Autowired private MockMvc mockMvc;

    @Test
    void shouldRegisterLogInAndReadOwnProfile() throws Exception {
        String registration = mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Nina", "lastName": "Api", "dateOfBirth": "1999-09-09"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists(TransactionIdFilter.HEADER))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String username = JsonPath.read(registration, "$.username");
        String password = JsonPath.read(registration, "$.password");

        String login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String auth = "Bearer " + JsonPath.read(login, "$.token");

        mockMvc.perform(get("/api/v1/trainees/" + username).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Nina"))
                .andExpect(jsonPath("$.dateOfBirth").value("1999-09-09"))
                .andExpect(jsonPath("$.trainers").isEmpty());

        mockMvc.perform(get("/api/v1/training-types").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void shouldProtectEndpointsThroughTheSecurityFilterChain() throws Exception {
        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldValidateRequestBodiesWithTheRealValidator() throws Exception {
        mockMvc.perform(post("/api/v1/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.specializationId").exists());
    }
}