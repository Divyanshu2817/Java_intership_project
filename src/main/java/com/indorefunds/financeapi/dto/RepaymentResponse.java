package com.indorefunds.financeapi.dto;

import com.indorefunds.financeapi.domain.Repayment;
import com.indorefunds.financeapi.domain.RepaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RepaymentResponse(int installmentNo, LocalDate scheduledDate, LocalDate dueDate, BigDecimal emiAmount,
                                BigDecimal amountPaid, LocalDate paidDate, String status) {
    /** An unpaid/partly-paid instalment whose due date has passed is reported as OVERDUE. */
    public static RepaymentResponse from(Repayment r, LocalDate today) {
        RepaymentStatus s = r.getStatus();
        if ((s == RepaymentStatus.PENDING || s == RepaymentStatus.PARTIAL) && r.getDueDate().isBefore(today)) {
            s = RepaymentStatus.OVERDUE;
        }
        return new RepaymentResponse(r.getInstallmentNo(), r.getScheduledDate(), r.getDueDate(), r.getEmiAmount(),
                r.getAmountPaid(), r.getPaidDate(), s.name());
    }
}
