package com.indorefunds.financeapi.dto;

import com.indorefunds.financeapi.domain.Loan;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanResponse(Long id, Long customerId, String customerName, BigDecimal principal, BigDecimal annualInterestRate,
                           int tenureMonths, LocalDate startDate, BigDecimal emiAmount, BigDecimal totalPayable, String status) {
    public static LoanResponse from(Loan l) {
        return new LoanResponse(l.getId(), l.getCustomer().getId(), l.getCustomer().getFullName(), l.getPrincipal(),
                l.getAnnualInterestRate(), l.getTenureMonths(), l.getStartDate(), l.getEmiAmount(),
                l.getEmiAmount().multiply(BigDecimal.valueOf(l.getTenureMonths())), l.getStatus().name());
    }
}
