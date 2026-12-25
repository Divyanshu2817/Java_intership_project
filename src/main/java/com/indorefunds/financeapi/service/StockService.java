package com.indorefunds.financeapi.service;

import com.indorefunds.financeapi.domain.Stock;
import com.indorefunds.financeapi.domain.StockPrice;
import com.indorefunds.financeapi.domain.StockSplit;
import com.indorefunds.financeapi.dto.FinancialResponse;
import com.indorefunds.financeapi.dto.PageResponse;
import com.indorefunds.financeapi.dto.PriceResponse;
import com.indorefunds.financeapi.dto.StockResponse;
import com.indorefunds.financeapi.exception.BadRequestException;
import com.indorefunds.financeapi.exception.ResourceNotFoundException;
import com.indorefunds.financeapi.repository.CompanyFinancialRepository;
import com.indorefunds.financeapi.repository.StockPriceRepository;
import com.indorefunds.financeapi.repository.StockRepository;
import com.indorefunds.financeapi.repository.StockSplitRepository;
import com.indorefunds.financeapi.util.SplitAdjuster;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StockService {
    private static final long MAX_RANGE_DAYS = 3660;

    private final StockRepository stocks;
    private final StockPriceRepository prices;
    private final StockSplitRepository splits;
    private final CompanyFinancialRepository financials;

    @Transactional(readOnly = true)
    public PageResponse<StockResponse> search(String q, String sector, Pageable pageable) {
        Specification<Stock> spec = (root, query, cb) -> cb.conjunction();
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("symbol")), like), cb.like(cb.lower(root.get("companyName")), like)));
        }
        if (sector != null && !sector.isBlank()) {
            String s = sector.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("sector")), s));
        }
        return PageResponse.from(stocks.findAll(spec, pageable).map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public StockResponse get(Long id) {
        return toResponse(find(id));
    }

    /**
     * Price history for a date range. This is the busiest endpoint (dashboards poll it), so results are cached;
     * the cache is Redis in Docker and an in-memory map locally.
     */
    @Cacheable(cacheNames = "stockPrices", key = "#stockId + ':' + #from + ':' + #to + ':' + #adjusted")
    @Transactional(readOnly = true)
    public List<PriceResponse> prices(Long stockId, LocalDate from, LocalDate to, boolean adjusted) {
        if (from.isAfter(to)) throw new BadRequestException("from must not be after to");
        if (ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) throw new BadRequestException("Date range must not exceed 10 years");
        find(stockId);
        List<StockSplit> stockSplits = adjusted ? splits.findByStockIdOrderByEffectiveDateAsc(stockId) : List.of();
        return prices.findByStockIdAndTradeDateBetweenOrderByTradeDateAsc(stockId, from, to).stream()
                .map(p -> new PriceResponse(p.getTradeDate(),
                        adjusted ? SplitAdjuster.adjust(p.getClosePrice(), p.getTradeDate(), stockSplits) : p.getClosePrice(),
                        adjusted))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FinancialResponse> financials(Long stockId) {
        find(stockId);
        return financials.findByStockIdOrderByFiscalYearAsc(stockId).stream().map(FinancialResponse::from).toList();
    }

    private Stock find(Long id) {
        return stocks.findById(id).orElseThrow(() -> new ResourceNotFoundException("Stock", id));
    }

    private StockResponse toResponse(Stock s) {
        BigDecimal last = prices.findFirstByStockIdOrderByTradeDateDesc(s.getId()).map(StockPrice::getClosePrice).orElse(null);
        return StockResponse.from(s, last);
    }
}
