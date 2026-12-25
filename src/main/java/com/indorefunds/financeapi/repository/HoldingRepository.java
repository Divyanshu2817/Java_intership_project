package com.indorefunds.financeapi.repository;

import com.indorefunds.financeapi.domain.Holding;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HoldingRepository extends JpaRepository<Holding, Long> {
    @EntityGraph(attributePaths = "stock")
    List<Holding> findByCustomerId(Long customerId);
    Optional<Holding> findByCustomerIdAndStockId(Long customerId, Long stockId);
    boolean existsByCustomerId(Long customerId);
}
