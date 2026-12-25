package com.indorefunds.financeapi.repository;

import com.indorefunds.financeapi.domain.Loan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LoanRepository extends JpaRepository<Loan, Long>, JpaSpecificationExecutor<Loan> {
    boolean existsByCustomerId(Long customerId);

    @Override
    @EntityGraph(attributePaths = "customer")
    Page<Loan> findAll(Specification<Loan> spec, Pageable pageable);
}
