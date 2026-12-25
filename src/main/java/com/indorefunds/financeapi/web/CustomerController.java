package com.indorefunds.financeapi.web;

import com.indorefunds.financeapi.domain.LoanStatus;
import com.indorefunds.financeapi.dto.*;
import com.indorefunds.financeapi.security.Perms;
import com.indorefunds.financeapi.service.CustomerService;
import com.indorefunds.financeapi.service.LoanService;
import com.indorefunds.financeapi.service.PortfolioService;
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
import java.util.Set;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Customers")
public class CustomerController {
    private static final Set<String> SORT = Set.of("id", "fullName", "email", "city", "createdAt");
    private static final Set<String> LOAN_SORT = Set.of("id", "principal", "startDate", "createdAt");

    private final CustomerService customers;
    private final LoanService loans;
    private final PortfolioService portfolios;

    @Operation(summary = "Search customers (text, city) with pagination and sorting")
    @GetMapping
    @PreAuthorize(Perms.STAFF_OR_ADMIN)
    public PageResponse<CustomerResponse> list(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) String city,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(defaultValue = "id") String sortBy,
                                               @RequestParam(defaultValue = "asc") String dir) {
        return customers.search(q, city, PageUtil.of(page, size, sortBy, dir, SORT));
    }

    @Operation(summary = "Create a customer")
    @PostMapping
    @PreAuthorize(Perms.STAFF_OR_ADMIN)
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest req) {
        CustomerResponse created = customers.create(req);
        return ResponseEntity.created(URI.create("/api/customers/" + created.id())).body(created);
    }

    @Operation(summary = "Get one customer")
    @GetMapping("/{id}")
    @PreAuthorize(Perms.STAFF_OR_ADMIN)
    public CustomerResponse get(@PathVariable Long id) {
        return customers.get(id);
    }

    @Operation(summary = "Update a customer")
    @PutMapping("/{id}")
    @PreAuthorize(Perms.STAFF_OR_ADMIN)
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody CustomerRequest req) {
        return customers.update(id, req);
    }

    @Operation(summary = "Delete a customer (admin only; blocked if loans/holdings exist)")
    @DeleteMapping("/{id}")
    @PreAuthorize(Perms.ADMIN)
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        customers.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "A customer's loans (staff/admin, or the linked user)")
    @GetMapping("/{id}/loans")
    @PreAuthorize(Perms.STAFF_OR_OWNER)
    public PageResponse<LoanResponse> customerLoans(@PathVariable Long id,
                                                    @RequestParam(required = false) LoanStatus status,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size,
                                                    @RequestParam(defaultValue = "id") String sortBy,
                                                    @RequestParam(defaultValue = "asc") String dir) {
        return loans.search(id, status, PageUtil.of(page, size, sortBy, dir, LOAN_SORT));
    }

    @Operation(summary = "Record a stock purchase for a customer")
    @PostMapping("/{id}/holdings")
    @PreAuthorize(Perms.STAFF_OR_ADMIN)
    public ResponseEntity<HoldingView> addHolding(@PathVariable Long id, @Valid @RequestBody HoldingRequest req) {
        return ResponseEntity.status(201).body(portfolios.addHolding(id, req));
    }

    @Operation(summary = "Portfolio valuation (staff/admin, or the linked user)")
    @GetMapping("/{id}/portfolio")
    @PreAuthorize(Perms.STAFF_OR_OWNER)
    public PortfolioResponse portfolio(@PathVariable Long id) {
        return portfolios.portfolio(id);
    }
}
