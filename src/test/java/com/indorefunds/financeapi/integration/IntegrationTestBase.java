package com.indorefunds.financeapi.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class IntegrationTestBase {
    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper mapper;

    protected JsonNode loginResponse(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(body);
    }

    protected String login(String username, String password) throws Exception {
        return "Bearer " + loginResponse(username, password).get("token").asText();
    }

    protected String admin() throws Exception { return login("admin", "Admin@123"); }
    protected String staff() throws Exception { return login("staff", "Staff@123"); }
    protected String user() throws Exception { return login("user", "User@123"); }

    protected long createCustomer(String bearer) throws Exception {
        String email = "t" + UUID.randomUUID().toString().substring(0, 8) + "@example.in";
        String body = """
                {"fullName":"Test Customer","email":"%s","phone":"9876543210","city":"Indore"}""".formatted(email);
        String res = mvc.perform(post("/api/customers").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(res).get("id").asLong();
    }

    protected JsonNode getJson(String url, String bearer) throws Exception {
        String res = mvc.perform(get(url).header("Authorization", bearer)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(res);
    }

    protected long stockId(String symbol, String bearer) throws Exception {
        return getJson("/api/stocks?q=" + symbol, bearer).get("content").get(0).get("id").asLong();
    }
}
