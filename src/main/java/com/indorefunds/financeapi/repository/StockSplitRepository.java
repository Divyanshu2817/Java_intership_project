package com.indorefunds.financeapi.repository;

import com.indorefunds.financeapi.domain.StockSplit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockSplitRepository extends JpaRepository<StockSplit, Long> {
    List<StockSplit> findByStockIdOrderByEffectiveDateAsc(Long stockId);
}
