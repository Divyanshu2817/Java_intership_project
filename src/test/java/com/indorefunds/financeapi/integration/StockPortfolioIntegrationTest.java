package com.indorefunds.financeapi.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StockPortfolioIntegrationTest extends IntegrationTestBase {

    private String range() {
        return "from=" + LocalDate.now().minusDays(365) + "&to=" + LocalDate.now();
    }

    @Test
    void listAndFilterStocksAvailableToAnyAuthenticatedUser() throws Exception {
        String u = user();
        assertThat(getJson("/api/stocks", u).get("totalElements").asInt()).isGreaterThanOrEqualTo(6);
        assertThat(getJson("/api/stocks?sector=it", u).get("totalElements").asInt()).isEqualTo(3);
        JsonNode tcs = getJson("/api/stocks?q=tata", u).get("content").get(0);
        assertThat(tcs.get("symbol").asText()).isEqualTo("TCS");
        assertThat(tcs.get("lastPrice").decimalValue()).isPositive();
        mvc.perform(get("/api/stocks/" + tcs.get("id").asLong()).header("Authorization", u)).andExpect(status().isOk());
        mvc.perform(get("/api/stocks/99999999").header("Authorization", u)).andExpect(status().isNotFound());
    }

    @Test
    void adjustedPricesUndoTheSplitCrash() throws Exception {
        String t = user();
        long id = stockId("HDFCBANK", t);
        JsonNode raw = getJson("/api/stocks/" + id + "/prices?" + range(), t);
        JsonNode adj = getJson("/api/stocks/" + id + "/prices?" + range() + "&adjusted=true", t);
        assertThat(raw.size()).isEqualTo(adj.size()).isGreaterThan(100);
        // first day is before the split (ratio 2): raw is twice the adjusted price
        double r0 = raw.get(0).get("closePrice").asDouble();
        double a0 = adj.get(0).get("closePrice").asDouble();
        assertThat(r0).isCloseTo(a0 * 2, within(0.01));
        assertThat(raw.get(0).get("adjusted").asBoolean()).isFalse();
        assertThat(adj.get(0).get("adjusted").asBoolean()).isTrue();
        // last day is after the split: no difference
        int last = raw.size() - 1;
        assertThat(raw.get(last).get("closePrice").asDouble()).isEqualTo(adj.get(last).get("closePrice").asDouble());
    }

    @Test
    void invalidPriceRangesAreRejected() throws Exception {
        String t = user();
        long id = stockId("TCS", t);
        mvc.perform(get("/api/stocks/" + id + "/prices?from=2026-02-01&to=2026-01-01").header("Authorization", t)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/stocks/" + id + "/prices?from=1990-01-01&to=2026-01-01").header("Authorization", t)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/stocks/" + id + "/prices?from=yesterday&to=today").header("Authorization", t)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/stocks/" + id + "/prices").header("Authorization", t)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/stocks/99999999/prices?" + range()).header("Authorization", t)).andExpect(status().isNotFound());
    }

    @Test
    void financialsAreNormalisedToRupeesAndShownInLakhs() throws Exception {
        String t = user();
        JsonNode wipro = getJson("/api/stocks/" + stockId("WIPRO", t) + "/financials", t);
        assertThat(wipro.size()).isEqualTo(2);
        // source said "9,03,030 L" (lakh) -> 903,030 lakh = 90,303,000,000 rupees
        assertThat(wipro.get(0).get("revenueInr").decimalValue()).isEqualByComparingTo("90303000000.00");
        assertThat(wipro.get(0).get("revenueLakhs").decimalValue()).isEqualByComparingTo("903030.00");
        JsonNode tcs = getJson("/api/stocks/" + stockId("TCS", t) + "/financials", t);
        // "2,25,458 Cr" -> 2,25,458 crore rupees
        assertThat(tcs.get(0).get("revenueInr").decimalValue()).isEqualByComparingTo("2254580000000.00");
        mvc.perform(get("/api/stocks/99999999/financials").header("Authorization", t)).andExpect(status().isNotFound());
    }

    @Test
    void buyingTwiceUsesWeightedAveragePriceAndPortfolioTotalsAreCorrect() throws Exception {
        String s = staff();
        long cid = createCustomer(s);
        long stock = stockId("ITC", s);
        String h1 = "{\"stockId\":%d,\"quantity\":10,\"buyPrice\":100}".formatted(stock);
        String h2 = "{\"stockId\":%d,\"quantity\":10,\"buyPrice\":200}".formatted(stock);
        mvc.perform(post("/api/customers/" + cid + "/holdings").header("Authorization", s).contentType(MediaType.APPLICATION_JSON).content(h1))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.quantity").value(10));
        mvc.perform(post("/api/customers/" + cid + "/holdings").header("Authorization", s).contentType(MediaType.APPLICATION_JSON).content(h2))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.quantity").value(20)).andExpect(jsonPath("$.avgBuyPrice").value(150.0));

        JsonNode p = getJson("/api/customers/" + cid + "/portfolio", s);
        assertThat(p.get("holdings").size()).isEqualTo(1);
        assertThat(p.get("totalInvested").decimalValue()).isEqualByComparingTo("3000.00");
        assertThat(p.get("unrealizedPnl").decimalValue())
                .isEqualByComparingTo(p.get("currentValue").decimalValue().subtract(p.get("totalInvested").decimalValue()));
    }

    @Test
    void holdingValidationAndMissingEntities() throws Exception {
        String s = staff();
        long cid = createCustomer(s);
        mvc.perform(post("/api/customers/" + cid + "/holdings").header("Authorization", s).contentType(MediaType.APPLICATION_JSON)
                .content("{\"stockId\":1,\"quantity\":0,\"buyPrice\":-1}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/customers/" + cid + "/holdings").header("Authorization", s).contentType(MediaType.APPLICATION_JSON)
                .content("{\"stockId\":99999999,\"quantity\":1,\"buyPrice\":10}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/customers/99999999/holdings").header("Authorization", s).contentType(MediaType.APPLICATION_JSON)
                .content("{\"stockId\":%d,\"quantity\":1,\"buyPrice\":10}".formatted(stockId("TCS", s)))).andExpect(status().isNotFound());
        mvc.perform(get("/api/customers/99999999/portfolio").header("Authorization", s)).andExpect(status().isNotFound());
    }

    @Test
    void usersSeeOnlyTheirOwnPortfolio() throws Exception {
        long own = loginResponse("user", "User@123").get("customerId").asLong();
        long other = createCustomer(staff());
        mvc.perform(get("/api/customers/" + own + "/portfolio").header("Authorization", user())).andExpect(status().isOk());
        mvc.perform(get("/api/customers/" + other + "/portfolio").header("Authorization", user()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/customers/" + own + "/holdings").header("Authorization", user()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"stockId\":1,\"quantity\":1,\"buyPrice\":10}")).andExpect(status().isForbidden());
    }
}
