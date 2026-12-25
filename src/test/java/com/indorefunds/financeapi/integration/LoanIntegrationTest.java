package com.indorefunds.financeapi.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoanIntegrationTest extends IntegrationTestBase {

    private JsonNode createLoan(String bearer, long customerId, String principal, String rate, int months, String start) throws Exception {
        String body = """
                {"customerId":%d,"principal":%s,"annualInterestRate":%s,"tenureMonths":%d,"startDate":"%s"}"""
                .formatted(customerId, principal, rate, months, start);
        String res = mvc.perform(post("/api/loans").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(res);
    }

    @Test
    void createLoanComputesEmiAndFullSchedule() throws Exception {
        String t = staff();
        long cid = createCustomer(t);
        String body = """
                {"customerId":%d,"principal":500000,"annualInterestRate":10,"tenureMonths":12,"startDate":"2026-01-15"}""".formatted(cid);
        mvc.perform(post("/api/loans").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.emiAmount", closeTo(43958.0, 1.0)))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.customerId").value(cid));
    }

    @Test
    void scheduleShiftsDueDatesOffHolidays() throws Exception {
        String t = staff();
        long cid = createCustomer(t);
        JsonNode loan = createLoan(t, cid, "100000", "12", 12, "2025-12-26");
        JsonNode schedule = getJson("/api/loans/" + loan.get("id").asLong() + "/schedule", t);
        assertThat(schedule.size()).isEqualTo(12);
        // 26 Jan 2026 is Republic Day -> first instalment shifts to Tuesday 27 Jan
        assertThat(schedule.get(0).get("scheduledDate").asText()).isEqualTo("2026-01-26");
        assertThat(schedule.get(0).get("dueDate").asText()).isEqualTo("2026-01-27");
        for (JsonNode r : schedule) {
            LocalDate due = LocalDate.parse(r.get("dueDate").asText());
            assertThat(due.getDayOfWeek()).isNotEqualTo(DayOfWeek.SUNDAY);
            assertThat(due).isAfterOrEqualTo(LocalDate.parse(r.get("scheduledDate").asText()));
        }
    }

    @Test
    void paymentIsAppliedOldestFirstAndPartialPaymentsAreTracked() throws Exception {
        String t = staff();
        long cid = createCustomer(t);
        JsonNode loan = createLoan(t, cid, "120000", "12", 6, "2026-01-05");
        long id = loan.get("id").asLong();
        BigDecimal emi = loan.get("emiAmount").decimalValue();

        String pay = "{\"amount\":%s,\"paidDate\":\"%s\"}".formatted(emi.multiply(new BigDecimal("1.5")).setScale(2, java.math.RoundingMode.HALF_UP), LocalDate.now());
        mvc.perform(post("/api/loans/" + id + "/repayments").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(pay))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));

        JsonNode schedule = getJson("/api/loans/" + id + "/schedule", t);
        assertThat(schedule.get(0).get("status").asText()).isEqualTo("PAID");
        assertThat(schedule.get(1).get("status").asText()).isIn("PARTIAL", "OVERDUE");
        assertThat(schedule.get(1).get("amountPaid").decimalValue()).isGreaterThan(BigDecimal.ZERO);
    }

    @Test
    void payingEverythingClosesTheLoanAndFurtherPaymentsAreRejected() throws Exception {
        String t = staff();
        long cid = createCustomer(t);
        JsonNode loan = createLoan(t, cid, "60000", "12", 3, "2026-01-05");
        long id = loan.get("id").asLong();
        BigDecimal total = loan.get("emiAmount").decimalValue().multiply(BigDecimal.valueOf(3));
        String pay = "{\"amount\":%s,\"paidDate\":\"%s\"}".formatted(total, LocalDate.now());
        mvc.perform(post("/api/loans/" + id + "/repayments").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(pay))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        mvc.perform(post("/api/loans/" + id + "/repayments").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":1.00,\"paidDate\":\"%s\"}".formatted(LocalDate.now()))).andExpect(status().isBadRequest());
    }

    @Test
    void overpaymentAndFutureOrNegativePaymentsAreRejected() throws Exception {
        String t = staff();
        long cid = createCustomer(t);
        long id = createLoan(t, cid, "60000", "12", 3, "2026-01-05").get("id").asLong();
        mvc.perform(post("/api/loans/" + id + "/repayments").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":9999999,\"paidDate\":\"%s\"}".formatted(LocalDate.now()))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/loans/" + id + "/repayments").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":-5,\"paidDate\":\"%s\"}".formatted(LocalDate.now()))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/loans/" + id + "/repayments").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":100,\"paidDate\":\"%s\"}".formatted(LocalDate.now().plusDays(5)))).andExpect(status().isBadRequest());
    }

    @Test
    void invalidLoanRequestsAreRejected() throws Exception {
        String t = staff();
        mvc.perform(post("/api/loans").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":1,\"principal\":10,\"annualInterestRate\":99,\"tenureMonths\":0,\"startDate\":\"2026-01-05\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/loans").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":99999999,\"principal\":50000,\"annualInterestRate\":10,\"tenureMonths\":6,\"startDate\":\"2026-01-05\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/loans/99999999").header("Authorization", t)).andExpect(status().isNotFound());
        mvc.perform(get("/api/loans/99999999/schedule").header("Authorization", t)).andExpect(status().isNotFound());
    }

    @Test
    void searchByCustomerAndStatusWithPagination() throws Exception {
        String t = staff();
        long cid = createCustomer(t);
        createLoan(t, cid, "50000", "11", 6, "2026-01-05");
        createLoan(t, cid, "70000", "11", 6, "2026-02-05");
        JsonNode page = getJson("/api/loans?customerId=" + cid + "&status=ACTIVE&size=1&sortBy=principal&dir=desc", t);
        assertThat(page.get("totalElements").asInt()).isEqualTo(2);
        assertThat(page.get("totalPages").asInt()).isEqualTo(2);
        assertThat(page.get("content").get(0).get("principal").decimalValue()).isEqualByComparingTo("70000");
        assertThat(getJson("/api/loans?customerId=" + cid + "&status=CLOSED", t).get("totalElements").asInt()).isZero();
        assertThat(getJson("/api/customers/" + cid + "/loans", t).get("totalElements").asInt()).isEqualTo(2);
        mvc.perform(get("/api/loans?customerId=99999999").header("Authorization", t)).andExpect(status().isNotFound());
        mvc.perform(get("/api/loans?status=WRONG").header("Authorization", t)).andExpect(status().isBadRequest());
    }

    @Test
    void userRoleCannotUseLoanEndpointsButCanSeeOwnLoans() throws Exception {
        mvc.perform(get("/api/loans").header("Authorization", user())).andExpect(status().isForbidden());
        long ownCustomerId = loginResponse("user", "User@123").get("customerId").asLong();
        mvc.perform(get("/api/customers/" + ownCustomerId + "/loans").header("Authorization", user())).andExpect(status().isOk());
        long other = createCustomer(staff());
        mvc.perform(get("/api/customers/" + other + "/loans").header("Authorization", user())).andExpect(status().isForbidden());
    }
}
