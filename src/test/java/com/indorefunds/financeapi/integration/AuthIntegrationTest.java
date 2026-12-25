package com.indorefunds.financeapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IntegrationTestBase {

    private String json(String u, String p) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(u, p);
    }

    @Test
    void loginReturnsJwtWithRole() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json("admin", "Admin@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void wrongPasswordAndUnknownUserGiveTheSameGeneric401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json("admin", "nope12345")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid username or password"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json("ghost", "nope12345")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void protectedEndpointWithoutTokenIsJson401() throws Exception {
        mvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    void garbageOrTamperedTokenIsRejected() throws Exception {
        mvc.perform(get("/api/customers").header("Authorization", "Bearer not.a.jwt")).andExpect(status().isUnauthorized());
        String t = admin();
        mvc.perform(get("/api/customers").header("Authorization", t + "x")).andExpect(status().isUnauthorized());
    }

    @Test
    void registrationCreatesLeastPrivilegedUserAndRejectsDuplicates() throws Exception {
        String name = "newuser" + System.nanoTime();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(name, "Passw0rdOK")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(name, "Passw0rdOK")))
                .andExpect(status().isConflict());
    }

    @Test
    void weakPasswordAndBadUsernameAreRejectedWithFieldErrors() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json("ab", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details[*]", hasItem(containsString("password"))))
                .andExpect(jsonPath("$.details[*]", hasItem(containsString("username"))));
    }

    @Test
    void roleBasedAccessIsEnforced() throws Exception {
        mvc.perform(get("/api/customers").header("Authorization", user())).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(get("/api/customers").header("Authorization", staff())).andExpect(status().isOk());
        mvc.perform(get("/api/customers").header("Authorization", admin())).andExpect(status().isOk());
    }

    @Test
    void adminCanPromoteUserButStaffCannot() throws Exception {
        String name = "promote" + System.nanoTime();
        String res = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(name, "Passw0rdOK")))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(res).get("id").asLong();
        String body = "{\"role\":\"STAFF\"}";

        mvc.perform(patch("/api/admin/users/" + id).header("Authorization", staff())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/admin/users/" + id).header("Authorization", admin())
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("STAFF"));
        mvc.perform(patch("/api/admin/users/999999").header("Authorization", admin())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
        mvc.perform(patch("/api/admin/users/" + id).header("Authorization", admin())
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"STAFF\",\"customerId\":999999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void responsesCarryRequestIdAndSecurityHeaders() throws Exception {
        mvc.perform(get("/api/stocks").header("Authorization", user()))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
