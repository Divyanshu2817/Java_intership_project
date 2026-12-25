package com.indorefunds.financeapi.web;

import com.indorefunds.financeapi.domain.LoanStatus;
import com.indorefunds.financeapi.dto.*;
import com.indorefunds.financeapi.security.Perms;
import com.indorefunds.financeapi.service.LoanService;
import com.indorefunds.financeapi.util.PageUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Loans")
@PreAuthorize(Perms.STAFF_OR_ADMIN)
public class LoanController {
    private static final Set<String> SORT = Set.of("id", "principal", "startDate", "createdAt");
    private final LoanService loans;

    @Operation(summary = "Create a loan; EMI and holiday-adjusted repayment schedule are generated automatically")
    @PostMapping
    public ResponseEntity<LoanResponse> create(@Valid @RequestBody LoanRequest req) {
        LoanResponse created = loans.create(req);
        return ResponseEntity.created(URI.create("/api/loans/" + created.id())).body(created);
    }

    @Operation(summary = "Search loans by customer and status, paginated")
    @GetMapping
    public PageResponse<LoanResponse> list(@RequestParam(required = false) Long customerId,
                                           @RequestParam(required = false) LoanStatus status,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(defaultValue = "id") String sortBy,
                                           @RequestParam(defaultValue = "asc") String dir) {
        return loans.search(customerId, status, PageUtil.of(page, size, sortBy, dir, SORT));
    }

    @Operation(summary = "Get one loan")
    @GetMapping("/{id}")
    public LoanResponse get(@PathVariable Long id) {
        return loans.get(id);
    }

    @Operation(summary = "Full repayment schedule (overdue instalments flagged)")
    @GetMapping("/{id}/schedule")
    public List<RepaymentResponse> schedule(@PathVariable Long id) {
        return loans.schedule(id);
    }

    @Operation(summary = "Record a repayment; applied to the oldest unpaid instalments first")
    @PostMapping("/{id}/repayments")
    public LoanResponse pay(@PathVariable Long id, @Valid @RequestBody PaymentRequest req) {
        return loans.recordPayment(id, req);
    }
}
