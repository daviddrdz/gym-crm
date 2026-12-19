package com.davidrdz.gymcrm.web;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:security")
@DirtiesContext
class SecurityIntegrationTest {
    private static final String PROFILE_URL = "/api/v1/trainees/";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtEncoder jwtEncoder;

    // --- public endpoints ---

    @Test
    void shouldReachRegistrationWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldKeepHealthEndpointPublic() throws Exception {
        mockMvc.perform(get("/actuator/health/trainingTypeCatalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    // --- authentication ---

    @Test
    void shouldAnswer401WithChallengeWhenTokenIsMissing() throws Exception {
        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldRejectMalformedToken() throws Exception {
        mockMvc.perform(get("/api/v1/training-types").header(HttpHeaders.AUTHORIZATION, "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectExpiredToken() throws Exception {
        String expired = sign(jwtEncoder, "Jane.Doe", Instant.now().minus(10, ChronoUnit.MINUTES));

        mockMvc.perform(get("/api/v1/training-types").header(HttpHeaders.AUTHORIZATION, bearer(expired)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectTokenSignedWithAnotherKey() throws Exception {
        JwtEncoder foreign = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                "another-secret-another-secret-0123456789".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        String forged = sign(foreign, "Jane.Doe", Instant.now().plus(1, ChronoUnit.HOURS));

        mockMvc.perform(get("/api/v1/training-types").header(HttpHeaders.AUTHORIZATION, bearer(forged)))
                .andExpect(status().isUnauthorized());
    }

    // --- login ---

    @Test
    void shouldLogInWithRegistrationCredentials() throws Exception {
        Account account = registerTrainee("Login", "Ok");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(account.username(), account.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void shouldRejectWrongPassword() throws Exception {
        Account account = registerTrainee("Login", "Wrong");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(account.username(), "wrong")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid username or password"));
    }

    @Test
    void shouldRejectUnknownUserWithTheSameAnswer() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("Ghost.User", "whatever")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid username or password"));
    }

    @Test
    void shouldBlockLoginAfterThreeFailuresEvenWithTheRightPassword() throws Exception {
        Account account = registerTrainee("Brute", "Force");

        for (int attempt = 0; attempt < 3; attempt++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginBody(account.username(), "wrong")))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(account.username(), account.password())))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    // --- authorization ---

    @Test
    void shouldAllowOwnResource() throws Exception {
        Account account = registerTrainee("Own", "Resource");

        mockMvc.perform(get(PROFILE_URL + account.username())
                        .header(HttpHeaders.AUTHORIZATION, bearer(account.token())))
                .andExpect(status().isOk());
    }

    @Test
    void shouldForbidAnotherUsersResource() throws Exception {
        Account jane = registerTrainee("Jane", "First");
        Account bob = registerTrainee("Bob", "Second");

        mockMvc.perform(get(PROFILE_URL + bob.username())
                        .header(HttpHeaders.AUTHORIZATION, bearer(jane.token())))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("You can only access your own resources"));
    }

    @Test
    void shouldForbidChangingAnotherUsersPassword() throws Exception {
        Account jane = registerTrainee("Jane", "Third");
        Account bob = registerTrainee("Bob", "Fourth");

        mockMvc.perform(put("/api/v1/users/" + bob.username() + "/password")
                        .header(HttpHeaders.AUTHORIZATION, bearer(jane.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\": \"x\", \"newPassword\": \"newPass456\"}"))
                .andExpect(status().isForbidden());
    }

    // --- logout ---

    @Test
    void shouldRejectTokenAfterLogout() throws Exception {
        Account account = registerTrainee("Logout", "Ok");
        String auth = bearer(account.token());

        mockMvc.perform(get(PROFILE_URL + account.username()).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/logout").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk());

        mockMvc.perform(get(PROFILE_URL + account.username()).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldKeepOtherTokensOfTheUserValidAfterLogout() throws Exception {
        Account account = registerTrainee("Logout", "Other");
        String loginBody = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(account.username(), account.password())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String secondToken = JsonPath.read(loginBody, "$.token");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(account.token())))
                .andExpect(status().isOk());

        mockMvc.perform(get(PROFILE_URL + account.username())
                        .header(HttpHeaders.AUTHORIZATION, bearer(secondToken)))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAnswerOkWhenLoggingOutWithoutValidToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer not.a.jwt"))
                .andExpect(status().isOk());
    }

    // --- helpers ---

    private record Account(String username, String password, String token) {
    }

    private Account registerTrainee(String firstName, String lastName) throws Exception {
        String body = mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"%s\", \"lastName\": \"%s\"}".formatted(firstName, lastName)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return new Account(JsonPath.read(body, "$.username"),
                JsonPath.read(body, "$.password"),
                JsonPath.read(body, "$.token"));
    }

    private static String loginBody(String username, String password) {
        return "{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static String sign(JwtEncoder encoder, String username, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(username)
                .issuedAt(expiresAt.minus(1, ChronoUnit.HOURS))
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}