package com.mlisboabreu.parking.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ParkingApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    // ---------- helpers ----------

    private ResultActions postJson(String url, Object body, String token) throws Exception {
        var request = post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) request.header("Authorization", "Bearer " + token);
        return mvc.perform(request);
    }

    /** Registers a brand new user (unique email per call) and returns a JWT. */
    private String newUserToken() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        var creds = java.util.Map.of("email", email, "password", "s3cretpass");
        postJson("/auth/register", creds, null).andExpect(status().isCreated());
        String body = postJson("/auth/login", creds, null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("accessToken").asText();
    }

    private long createVehicle(String token, String plate) throws Exception {
        String body = postJson("/vehicles", java.util.Map.of("plate", plate, "model", "Fiat Uno"), token)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private static String plate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 7).toUpperCase();
    }

    // ---------- auth ----------

    @Test
    void protectedEndpointWithoutTokenReturns401() throws Exception {
        mvc.perform(get("/vehicles")).andExpect(status().isUnauthorized());
        mvc.perform(get("/vehicles").header("Authorization", "Bearer garbage"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        postJson("/auth/register", java.util.Map.of("email", email, "password", "s3cretpass"), null)
                .andExpect(status().isCreated());
        postJson("/auth/login", java.util.Map.of("email", email, "password", "wrong-pass"), null)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerDuplicatedEmailReturns409AndInvalidBodyReturns400() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        var creds = java.util.Map.of("email", email, "password", "s3cretpass");
        postJson("/auth/register", creds, null).andExpect(status().isCreated());
        postJson("/auth/register", creds, null).andExpect(status().isConflict());

        postJson("/auth/register", java.util.Map.of("email", "not-an-email", "password", "123"), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.email").exists())
                .andExpect(jsonPath("$.fields.password").exists());
    }

    // ---------- vehicles and sessions ----------

    @Test
    void fullParkingFlow() throws Exception {
        String token = newUserToken();
        String plate = plate();
        long vehicleId = createVehicle(token, plate);

        mvc.perform(get("/vehicles").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].plate").value(plate));

        String entry = postJson("/vehicles/" + vehicleId + "/entry", java.util.Map.of(), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.open").value(true))
                .andReturn().getResponse().getContentAsString();
        long sessionId = json.readTree(entry).get("id").asLong();

        // cannot enter twice
        postJson("/vehicles/" + vehicleId + "/entry", java.util.Map.of(), token).andExpect(status().isConflict());

        // leaving right away is inside the free period
        JsonNode exited = json.readTree(postJson("/sessions/" + sessionId + "/exit", java.util.Map.of(), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(false))
                .andReturn().getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertEquals(0, exited.get("fee").decimalValue().compareTo(java.math.BigDecimal.ZERO));

        // cannot leave twice
        postJson("/sessions/" + sessionId + "/exit", java.util.Map.of(), token).andExpect(status().isConflict());

        mvc.perform(get("/sessions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].plate").value(plate));
    }

    @Test
    void duplicatedPlateReturns409AndInvalidPlateReturns400() throws Exception {
        String token = newUserToken();
        String plate = plate();
        createVehicle(token, plate);
        postJson("/vehicles", java.util.Map.of("plate", plate, "model", "Gol"), token)
                .andExpect(status().isConflict());
        postJson("/vehicles", java.util.Map.of("plate", "12", "model", "Gol"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.plate").exists());
    }

    @Test
    void userCannotSeeOrUseAnotherUsersData() throws Exception {
        String owner = newUserToken();
        String intruder = newUserToken();
        long vehicleId = createVehicle(owner, plate());
        String entry = postJson("/vehicles/" + vehicleId + "/entry", java.util.Map.of(), owner)
                .andReturn().getResponse().getContentAsString();
        long sessionId = json.readTree(entry).get("id").asLong();

        postJson("/vehicles/" + vehicleId + "/entry", java.util.Map.of(), intruder).andExpect(status().isNotFound());
        postJson("/sessions/" + sessionId + "/exit", java.util.Map.of(), intruder).andExpect(status().isNotFound());
        mvc.perform(get("/vehicles").header("Authorization", "Bearer " + intruder))
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void revenueSumsClosedSessionsInPeriod() throws Exception {
        String token = newUserToken();
        mvc.perform(get("/sessions/revenue")
                        .param("from", "2020-01-01T00:00:00Z").param("to", "2100-01-01T00:00:00Z")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));

        mvc.perform(get("/sessions/revenue")
                        .param("from", "2100-01-01T00:00:00Z").param("to", "2020-01-01T00:00:00Z")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }
}
