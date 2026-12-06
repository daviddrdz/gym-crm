package com.davidrdz.gymcrm.web;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.web.filter.RequestLoggingFilter;
import com.davidrdz.gymcrm.web.filter.TransactionIdFilter;
import com.davidrdz.gymcrm.web.security.BasicAuth;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig({AppConfig.class, WebConfig.class})
@TestPropertySource(properties = "db.url=jdbc:h2:mem:api")
@DirtiesContext
class ApiIntegrationTest {
    @Autowired private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new TransactionIdFilter(), new RequestLoggingFilter())
                .build();
    }

    @Test
    void shouldRegisterLogInAndReadOwnProfile() throws Exception {
        String body = mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Nina", "lastName": "Api", "dateOfBirth": "1999-09-09"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists(TransactionIdFilter.HEADER))
                .andReturn().getResponse().getContentAsString();
        String username = JsonPath.read(body, "$.username");
        String password = JsonPath.read(body, "$.password");
        String auth = BasicAuth.header(username, password);

        mockMvc.perform(get("/api/v1/auth/login").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk());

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
    void shouldProtectEndpointsThroughTheRegisteredInterceptor() throws Exception {
        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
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