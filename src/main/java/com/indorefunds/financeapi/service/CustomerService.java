package com.indorefunds.financeapi.service;

import com.indorefunds.financeapi.domain.Customer;
import com.indorefunds.financeapi.dto.CustomerRequest;
import com.indorefunds.financeapi.dto.CustomerResponse;
import com.indorefunds.financeapi.dto.PageResponse;
import com.indorefunds.financeapi.exception.ConflictException;
import com.indorefunds.financeapi.exception.ResourceNotFoundException;
import com.indorefunds.financeapi.repository.CustomerRepository;
import com.indorefunds.financeapi.repository.HoldingRepository;
import com.indorefunds.financeapi.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository customers;
    private final LoanRepository loans;
    private final HoldingRepository holdings;

    @Transactional
    public CustomerResponse create(CustomerRequest req) {
        if (customers.existsByEmailIgnoreCase(req.email())) throw new ConflictException("A customer with this email already exists");
        if (req.pan() != null && customers.existsByPan(req.pan())) throw new ConflictException("A customer with this PAN already exists");
        Customer c = new Customer();
        apply(c, req);
        return CustomerResponse.from(customers.save(c));
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> search(String q, String city, Pageable pageable) {
        Specification<Customer> spec = (root, query, cb) -> cb.conjunction();
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("fullName")), like), cb.like(cb.lower(root.get("email")), like)));
        }
        if (city != null && !city.isBlank()) {
            String c = city.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("city")), c));
        }
        return PageResponse.from(customers.findAll(spec, pageable).map(CustomerResponse::from));
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(Long id) {
        return CustomerResponse.from(find(id));
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest req) {
        Customer c = find(id);
        if (!c.getEmail().equalsIgnoreCase(req.email()) && customers.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictException("A customer with this email already exists");
        }
        if (req.pan() != null && !req.pan().equals(c.getPan()) && customers.existsByPan(req.pan())) {
            throw new ConflictException("A customer with this PAN already exists");
        }
        apply(c, req);
        return CustomerResponse.from(c);
    }

    @Transactional
    public void delete(Long id) {
        Customer c = find(id);
        if (loans.existsByCustomerId(id) || holdings.existsByCustomerId(id)) {
            throw new ConflictException("Customer has loans or holdings and cannot be deleted");
        }
        customers.delete(c);
    }

    private Customer find(Long id) {
        return customers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    private void apply(Customer c, CustomerRequest r) {
        c.setFullName(r.fullName().trim());
        c.setEmail(r.email().trim().toLowerCase());
        c.setPhone(r.phone());
        c.setCity(r.city() == null ? null : r.city().trim());
        c.setPan(r.pan());
    }
}
