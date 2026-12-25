package com.indorefunds.financeapi.seed;

import com.indorefunds.financeapi.domain.*;
import com.indorefunds.financeapi.dto.HoldingRequest;
import com.indorefunds.financeapi.dto.LoanRequest;
import com.indorefunds.financeapi.dto.LoanResponse;
import com.indorefunds.financeapi.dto.PaymentRequest;
import com.indorefunds.financeapi.repository.*;
import com.indorefunds.financeapi.service.LoanService;
import com.indorefunds.financeapi.service.PortfolioService;
import com.indorefunds.financeapi.util.HolidayCalendar;
import com.indorefunds.financeapi.util.MoneyNormalizer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Seeds illustrative (NOT real) data and deliberately keeps the "messy" shapes of the source records, cleaning them
 * on the way in:
 *  - amounts arrive as "5 lakh", "7.5L", "Rs 12,00,000", "1.2 Cr" or plain rupees  -> MoneyNormalizer
 *  - EMI dates fall on Sundays / 2nd-4th Saturdays / national holidays             -> HolidayCalendar shifts due dates
 *  - stock prices are stored raw, so a split shows up as a fake price crash         -> adjusted view divides by split ratio
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private record CustomerSeed(String name, String email, String phone, String city, String pan) {}
    private record StockSeed(String symbol, String name, String sector, double price, Integer splitDaysAgo, double ratio) {}
    private record LoanSeed(int customer, String principal, String rate, int months, LocalDate start, int emisPaid) {}
    private record FinSeed(String symbol, int year, String revenue, String profit) {}

    private final UserRepository users;
    private final CustomerRepository customers;
    private final StockRepository stocks;
    private final StockPriceRepository prices;
    private final StockSplitRepository splits;
    private final CompanyFinancialRepository financials;
    private final LoanService loanService;
    private final PortfolioService portfolioService;
    private final PasswordEncoder encoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            log.info("Seed skipped: data already present");
            return;
        }
        List<Customer> cs = seedCustomers();
        seedUsers(cs.get(0));
        List<Stock> st = seedStocks();
        seedFinancials(st);
        seedLoans(cs);
        seedHoldings(cs, st);
        log.info("Seed complete customers={} stocks={}", cs.size(), st.size());
    }

    private List<Customer> seedCustomers() {
        List<CustomerSeed> seeds = List.of(
                new CustomerSeed("Aarav Sharma", "aarav.sharma@example.in", "9826012345", "Indore", "ABCPS1234A"),
                new CustomerSeed("Priya Verma", "priya.verma@example.in", "9893023456", "Indore", "BCDPV2345B"),
                new CustomerSeed("Rohan Joshi", "rohan.joshi@example.in", "9755034567", "Bhopal", "CDEPJ3456C"),
                new CustomerSeed("Neha Patidar", "neha.patidar@example.in", "9425045678", "Ujjain", "DEFPP4567D"),
                new CustomerSeed("Vikram Chouhan", "vikram.chouhan@example.in", "9977056789", "Dewas", "EFGPC5678E"),
                new CustomerSeed("Sneha Jain", "sneha.jain@example.in", "9300067890", "Indore", null));
        List<Customer> out = new ArrayList<>();
        for (CustomerSeed s : seeds) {
            Customer c = new Customer();
            c.setFullName(s.name());
            c.setEmail(s.email());
            c.setPhone(s.phone());
            c.setCity(s.city());
            c.setPan(s.pan());
            out.add(customers.save(c));
        }
        return out;
    }

    private void seedUsers(Customer linked) {
        save("admin", "Admin@123", Role.ADMIN, null);
        save("staff", "Staff@123", Role.STAFF, null);
        save("user", "User@123", Role.USER, linked.getId());
    }

    private void save(String username, String password, Role role, Long customerId) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        u.setCustomerId(customerId);
        users.save(u);
    }

    private List<Stock> seedStocks() {
        List<StockSeed> seeds = List.of(
                new StockSeed("RELIANCE", "Reliance Industries Ltd", "Energy", 2800, null, 1),
                new StockSeed("TCS", "Tata Consultancy Services Ltd", "IT", 3900, null, 1),
                new StockSeed("INFY", "Infosys Ltd", "IT", 1500, null, 1),
                new StockSeed("HDFCBANK", "HDFC Bank Ltd", "Banking", 1650, 200, 2),
                new StockSeed("ITC", "ITC Ltd", "FMCG", 450, null, 1),
                new StockSeed("WIPRO", "Wipro Ltd", "IT", 300, 120, 5));
        LocalDate end = LocalDate.now();
        List<Stock> out = new ArrayList<>();
        int idx = 0;
        for (StockSeed s : seeds) {
            Stock stock = new Stock();
            stock.setSymbol(s.symbol());
            stock.setCompanyName(s.name());
            stock.setSector(s.sector());
            stock = stocks.save(stock);
            out.add(stock);

            LocalDate splitDate = s.splitDaysAgo() == null ? null : end.minusDays(s.splitDaysAgo());
            if (splitDate != null) {
                StockSplit sp = new StockSplit();
                sp.setStock(stock);
                sp.setEffectiveDate(splitDate);
                sp.setRatio(BigDecimal.valueOf(s.ratio()));
                splits.save(sp);
            }
            Random rnd = new Random(42L + idx++);
            double adjusted = s.price() * 0.9;
            List<StockPrice> batch = new ArrayList<>();
            for (LocalDate d = end.minusDays(365); !d.isAfter(end); d = d.plusDays(1)) {
                if (HolidayCalendar.isHoliday(d)) continue;
                adjusted *= 1 + rnd.nextGaussian() * 0.012;
                // raw prices before a split are recorded at the old, higher level (the "messy" part)
                double raw = (splitDate != null && d.isBefore(splitDate)) ? adjusted * s.ratio() : adjusted;
                StockPrice p = new StockPrice();
                p.setStock(stock);
                p.setTradeDate(d);
                p.setClosePrice(BigDecimal.valueOf(raw).setScale(4, RoundingMode.HALF_UP));
                batch.add(p);
            }
            prices.saveAll(batch);
        }
        return out;
    }

    private void seedFinancials(List<Stock> st) {
        // Illustrative figures with deliberately mixed units: crore, lakh and plain rupees.
        List<FinSeed> seeds = List.of(
                new FinSeed("RELIANCE", 2023, "8,76,000 Cr", "73,000 Cr"), new FinSeed("RELIANCE", 2024, "9,00,000 Cr", "79,000 Cr"),
                new FinSeed("TCS", 2023, "2,25,458 Cr", "42,147 Cr"), new FinSeed("TCS", 2024, "2,40,893 Cr", "45,908 Cr"),
                new FinSeed("INFY", 2023, "1,46,767 cr", "24,095 cr"), new FinSeed("INFY", 2024, "1,53,670 cr", "26,248 cr"),
                new FinSeed("HDFCBANK", 2023, "1,67,695 Cr", "44,109 Cr"), new FinSeed("HDFCBANK", 2024, "2,98,000 Cr", "60,812 Cr"),
                new FinSeed("ITC", 2023, "7,45,12,00,000", "1,94,10,00,000"), new FinSeed("ITC", 2024, "7,56,00,00,000", "2,00,00,00,000"),
                new FinSeed("WIPRO", 2023, "9,03,030 L", "1,10,450 L"), new FinSeed("WIPRO", 2024, "8,97,603 L", "1,10,445 L"));
        for (FinSeed f : seeds) {
            Stock stock = st.stream().filter(s -> s.getSymbol().equals(f.symbol())).findFirst().orElseThrow();
            CompanyFinancial cf = new CompanyFinancial();
            cf.setStock(stock);
            cf.setFiscalYear(f.year());
            cf.setRevenueInr(MoneyNormalizer.toRupees(f.revenue()));
            cf.setNetProfitInr(MoneyNormalizer.toRupees(f.profit()));
            financials.save(cf);
        }
    }

    private void seedLoans(List<Customer> cs) {
        List<LoanSeed> seeds = List.of(
                new LoanSeed(0, "5 lakh", "10.5", 24, LocalDate.of(2025, 12, 26), 3),
                new LoanSeed(1, "250000", "12", 12, LocalDate.of(2026, 1, 10), 6),
                new LoanSeed(2, "7.5L", "9.25", 36, LocalDate.of(2025, 11, 30), 0),
                new LoanSeed(3, "Rs 12,00,000", "8.75", 60, LocalDate.of(2026, 2, 28), 2),
                new LoanSeed(4, "1.2 Cr", "8.5", 120, LocalDate.of(2026, 3, 31), 0),
                new LoanSeed(5, "3 lakh", "14", 18, LocalDate.of(2026, 5, 1), 1));
        for (LoanSeed s : seeds) {
            LoanResponse loan = loanService.create(new LoanRequest(cs.get(s.customer()).getId(),
                    MoneyNormalizer.toRupees(s.principal()), new BigDecimal(s.rate()), s.months(), s.start()));
            if (s.emisPaid() > 0) {
                loanService.recordPayment(loan.id(),
                        new PaymentRequest(loan.emiAmount().multiply(BigDecimal.valueOf(s.emisPaid())), LocalDate.now()));
            }
        }
    }

    private void seedHoldings(List<Customer> cs, List<Stock> st) {
        int[] qty = {10, 25, 40, 15, 100, 60};
        for (int i = 0; i < cs.size(); i++) {
            for (int j = 0; j < 2; j++) {
                Stock s = st.get((i + j) % st.size());
                BigDecimal last = prices.findFirstByStockIdOrderByTradeDateDesc(s.getId()).orElseThrow().getClosePrice();
                BigDecimal buy = last.multiply(new BigDecimal("0.95")).setScale(2, RoundingMode.HALF_UP);
                portfolioService.addHolding(cs.get(i).getId(), new HoldingRequest(s.getId(), qty[(i + j) % qty.length], buy));
            }
        }
    }
}
