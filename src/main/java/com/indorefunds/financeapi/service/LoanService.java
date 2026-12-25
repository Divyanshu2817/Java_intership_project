package com.indorefunds.financeapi.service;

import com.indorefunds.financeapi.domain.*;
import com.indorefunds.financeapi.dto.*;
import com.indorefunds.financeapi.exception.BadRequestException;
import com.indorefunds.financeapi.exception.ResourceNotFoundException;
import com.indorefunds.financeapi.repository.CustomerRepository;
import com.indorefunds.financeapi.repository.LoanRepository;
import com.indorefunds.financeapi.util.EmiCalculator;
import com.indorefunds.financeapi.util.HolidayCalendar;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanService {
    private final LoanRepository loans;
    private final CustomerRepository customers;

    @Transactional
    public LoanResponse create(LoanRequest req) {
        Customer customer = customers.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", req.customerId()));
        Loan loan = new Loan();
        loan.setCustomer(customer);
        loan.setPrincipal(req.principal());
        loan.setAnnualInterestRate(req.annualInterestRate());
        loan.setTenureMonths(req.tenureMonths());
        loan.setStartDate(req.startDate());
        BigDecimal emi = EmiCalculator.emi(req.principal(), req.annualInterestRate(), req.tenureMonths());
        loan.setEmiAmount(emi);
        for (int i = 1; i <= req.tenureMonths(); i++) {
            Repayment r = new Repayment();
            r.setLoan(loan);
            r.setInstallmentNo(i);
            LocalDate scheduled = req.startDate().plusMonths(i);
            r.setScheduledDate(scheduled);
            r.setDueDate(HolidayCalendar.nextBusinessDay(scheduled));
            r.setEmiAmount(emi);
            loan.getRepayments().add(r);
        }
        return LoanResponse.from(loans.save(loan));
    }

    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> search(Long customerId, LoanStatus status, Pageable pageable) {
        if (customerId != null && !customers.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer", customerId);
        }
        Specification<Loan> spec = (root, q, cb) -> cb.conjunction();
        if (customerId != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("customer").get("id"), customerId));
        if (status != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        return PageResponse.from(loans.findAll(spec, pageable).map(LoanResponse::from));
    }

    @Transactional(readOnly = true)
    public LoanResponse get(Long id) {
        return LoanResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public List<RepaymentResponse> schedule(Long id) {
        LocalDate today = LocalDate.now();
        return find(id).getRepayments().stream().map(r -> RepaymentResponse.from(r, today)).toList();
    }

    /** Applies a payment to the oldest unpaid instalments first; closes the loan when everything is paid. */
    @Transactional
    public LoanResponse recordPayment(Long id, PaymentRequest req) {
        Loan loan = find(id);
        if (loan.getStatus() == LoanStatus.CLOSED) throw new BadRequestException("Loan is already closed");
        BigDecimal outstanding = loan.getRepayments().stream()
                .map(r -> r.getEmiAmount().subtract(r.getAmountPaid())).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (req.amount().compareTo(outstanding) > 0) {
            throw new BadRequestException("Payment exceeds the outstanding amount of " + outstanding);
        }
        BigDecimal remaining = req.amount();
        for (Repayment r : loan.getRepayments()) {
            if (remaining.signum() == 0) break;
            if (r.getStatus() == RepaymentStatus.PAID) continue;
            BigDecimal due = r.getEmiAmount().subtract(r.getAmountPaid());
            BigDecimal pay = remaining.min(due);
            r.setAmountPaid(r.getAmountPaid().add(pay));
            r.setPaidDate(req.paidDate());
            r.setStatus(r.getAmountPaid().compareTo(r.getEmiAmount()) >= 0 ? RepaymentStatus.PAID : RepaymentStatus.PARTIAL);
            remaining = remaining.subtract(pay);
        }
        if (loan.getRepayments().stream().allMatch(r -> r.getStatus() == RepaymentStatus.PAID)) {
            loan.setStatus(LoanStatus.CLOSED);
        }
        return LoanResponse.from(loan);
    }

    private Loan find(Long id) {
        return loans.findById(id).orElseThrow(() -> new ResourceNotFoundException("Loan", id));
    }
}
