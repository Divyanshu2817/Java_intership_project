package com.indorefunds.financeapi.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "repayments")
@Getter @Setter @NoArgsConstructor
public class Repayment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;
    @Column(name = "installment_no", nullable = false)
    private int installmentNo;
    /** Nominal date (start date + n months). */
    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;
    /** Actual due date after shifting for Sundays, 2nd/4th Saturdays and national holidays. */
    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;
    @Column(name = "emi_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal emiAmount;
    @Column(name = "amount_paid", nullable = false, precision = 15, scale = 2)
    private BigDecimal amountPaid = BigDecimal.ZERO;
    @Column(name = "paid_date")
    private LocalDate paidDate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private RepaymentStatus status = RepaymentStatus.PENDING;
}
