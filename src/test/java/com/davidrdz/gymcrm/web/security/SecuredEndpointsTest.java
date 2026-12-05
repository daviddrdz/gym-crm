package com.davidrdz.gymcrm.web.security;

import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SecuredEndpointsTest {
    private final GymCrmFacade facade = mock(GymCrmFacade.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SampleController())
                .addInterceptors(new AuthenticationInterceptor(facade))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldAllowPublicEndpointWithoutCredentials() throws Exception {
        mockMvc.perform(post("/api/v1/trainees"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAnswer401WithChallengeWhenCredentialsAreMissing() throws Exception {
        mockMvc.perform(get("/api/v1/trainees/Jane.Doe"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"gym-crm\""))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldAnswer403ForAnotherUsersResource() throws Exception {
        mockMvc.perform(get("/api/v1/trainees/Bob.Stone").header(HttpHeaders.AUTHORIZATION, basic("Jane.Doe:secret123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowOwnResource() throws Exception {
        mockMvc.perform(get("/api/v1/trainees/Jane.Doe").header(HttpHeaders.AUTHORIZATION, basic("Jane.Doe:secret123")))
                .andExpect(status().isOk())
                .andExpect(content().string("Jane.Doe"));
    }

    private static String basic(String credentials) {
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    @RestController
    static class SampleController {
        @PublicEndpoint
        @PostMapping("/api/v1/trainees")
        public void register() {
        }

        @GetMapping("/api/v1/trainees/{username}")
        public String profile(@PathVariable String username) {
            return username;
        }
    }
}