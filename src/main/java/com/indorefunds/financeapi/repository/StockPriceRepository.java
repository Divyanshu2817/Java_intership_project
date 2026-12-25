package com.indorefunds.financeapi.repository;

import com.indorefunds.financeapi.domain.StockPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StockPriceRepository extends JpaRepository<StockPrice, Long> {
    List<StockPrice> findByStockIdAndTradeDateBetweenOrderByTradeDateAsc(Long stockId, LocalDate from, LocalDate to);
    Optional<StockPrice> findFirstByStockIdOrderByTradeDateDesc(Long stockId);
}
