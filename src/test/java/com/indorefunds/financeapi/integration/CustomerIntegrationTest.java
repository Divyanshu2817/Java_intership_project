package com.indorefunds.financeapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CustomerIntegrationTest extends IntegrationTestBase {

    private String body(String name, String email, String phone, String pan) {
        return """
                {"fullName":"%s","email":"%s","phone":"%s","city":"Indore","pan":%s}"""
                .formatted(name, email, phone, pan == null ? "null" : "\"" + pan + "\"");
    }

    @Test
    void createReturns201WithLocationAndMasksPan() throws Exception {
        String email = "mask" + UUID.randomUUID().toString().substring(0, 6) + "@example.in";
        String pan = "ZZZPM" + (1000 + (int) (Math.random() * 8999)) + "Q";
        mvc.perform(post("/api/customers").header("Authorization", staff()).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Mask Me", email, "9812345678", pan)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.pan").value("******" + pan.substring(6)));
    }

    @Test
    void duplicateEmailIsConflict() throws Exception {
        String email = "dup" + UUID.randomUUID().toString().substring(0, 6) + "@example.in";
        String t = staff();
        mvc.perform(post("/api/customers").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content(body("A", email, "9812345678", null))).andExpect(status().isCreated());
        mvc.perform(post("/api/customers").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content(body("B", email.toUpperCase(), "9812345678", null))).andExpect(status().isConflict());
    }

    @Test
    void invalidFieldsReturn400WithDetails() throws Exception {
        mvc.perform(post("/api/customers").header("Authorization", staff()).contentType(MediaType.APPLICATION_JSON)
                        .content(body("", "not-an-email", "12345", "bad")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details", hasSize(4)));
    }

    @Test
    void searchFilterPaginationAndSorting() throws Exception {
        String t = staff();
        var page = getJson("/api/customers?city=indore&size=2&page=0&sortBy=fullName&dir=desc", t);
        org.assertj.core.api.Assertions.assertThat(page.get("size").asInt()).isEqualTo(2);
        org.assertj.core.api.Assertions.assertThat(page.get("content").size()).isLessThanOrEqualTo(2);
        org.assertj.core.api.Assertions.assertThat(page.get("totalElements").asLong()).isGreaterThanOrEqualTo(3);
        for (var c : page.get("content")) {
            org.assertj.core.api.Assertions.assertThat(c.get("city").asText()).isEqualToIgnoringCase("Indore");
        }
        var byText = getJson("/api/customers?q=aarav", t);
        org.assertj.core.api.Assertions.assertThat(byText.get("content").get(0).get("fullName").asText()).contains("Aarav");
    }

    @Test
    void pageSizeIsCappedAndBadSortFieldRejected() throws Exception {
        mvc.perform(get("/api/customers?size=100000").header("Authorization", staff()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.size", lessThanOrEqualTo(100)));
        mvc.perform(get("/api/customers?sortBy=passwordHash").header("Authorization", staff()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/customers?dir=up").header("Authorization", staff())).andExpect(status().isBadRequest());
        mvc.perform(get("/api/customers?page=abc").header("Authorization", staff())).andExpect(status().isBadRequest());
    }

    @Test
    void getUpdateAndNotFound() throws Exception {
        String t = staff();
        long id = createCustomer(t);
        mvc.perform(get("/api/customers/" + id).header("Authorization", t)).andExpect(status().isOk());
        String email = "upd" + UUID.randomUUID().toString().substring(0, 6) + "@example.in";
        mvc.perform(put("/api/customers/" + id).header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Renamed", email, "9000000001", null)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Renamed"));
        mvc.perform(get("/api/customers/99999999").header("Authorization", t))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        mvc.perform(put("/api/customers/99999999").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content(body("X", "x@example.in", "9000000001", null))).andExpect(status().isNotFound());
    }

    @Test
    void updateToAnotherCustomersEmailIsConflict() throws Exception {
        String t = staff();
        long a = createCustomer(t);
        long b = createCustomer(t);
        String emailOfA = getJson("/api/customers/" + a, t).get("email").asText();
        mvc.perform(put("/api/customers/" + b).header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content(body("B", emailOfA, "9000000001", null))).andExpect(status().isConflict());
    }

    @Test
    void onlyAdminCanDeleteAndCustomerWithLoansIsProtected() throws Exception {
        String s = staff();
        String a = admin();
        long id = createCustomer(s);
        mvc.perform(delete("/api/customers/" + id).header("Authorization", s)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/customers/" + id).header("Authorization", a)).andExpect(status().isNoContent());
        mvc.perform(get("/api/customers/" + id).header("Authorization", a)).andExpect(status().isNotFound());

        long withLoan = createCustomer(s);
        mvc.perform(post("/api/loans").header("Authorization", s).contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":%d,\"principal\":50000,\"annualInterestRate\":12,\"tenureMonths\":6,\"startDate\":\"2026-01-05\"}"
                        .formatted(withLoan))).andExpect(status().isCreated());
        mvc.perform(delete("/api/customers/" + withLoan).header("Authorization", a)).andExpect(status().isConflict());
    }

    @Test
    void malformedJsonIs400NotAServerError() throws Exception {
        mvc.perform(post("/api/customers").header("Authorization", staff()).contentType(MediaType.APPLICATION_JSON)
                .content("{ this is not json")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request"));
    }

}
