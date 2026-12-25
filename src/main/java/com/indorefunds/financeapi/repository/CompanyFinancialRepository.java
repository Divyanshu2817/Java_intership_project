package com.indorefunds.financeapi.repository;

import com.indorefunds.financeapi.domain.CompanyFinancial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CompanyFinancialRepository extends JpaRepository<CompanyFinancial, Long> {
    List<CompanyFinancial> findByStockIdOrderByFiscalYearAsc(Long stockId);
}
