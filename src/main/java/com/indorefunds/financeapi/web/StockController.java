package com.indorefunds.financeapi.web;

import com.indorefunds.financeapi.dto.*;
import com.indorefunds.financeapi.service.StockService;
import com.indorefunds.financeapi.util.PageUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/stocks")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Stocks")
public class StockController {
    private static final Set<String> SORT = Set.of("id", "symbol", "companyName", "sector");
    private final StockService stocks;

    @Operation(summary = "Search stocks by symbol/name and sector (any authenticated user)")
    @GetMapping
    public PageResponse<StockResponse> list(@RequestParam(required = false) String q,
                                            @RequestParam(required = false) String sector,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size,
                                            @RequestParam(defaultValue = "symbol") String sortBy,
                                            @RequestParam(defaultValue = "asc") String dir) {
        return stocks.search(q, sector, PageUtil.of(page, size, sortBy, dir, SORT));
    }

    @Operation(summary = "Get one stock with its latest close")
    @GetMapping("/{id}")
    public StockResponse get(@PathVariable Long id) {
        return stocks.get(id);
    }

    @Operation(summary = "Daily close prices for a date range. adjusted=true divides pre-split prices by the split ratio. Cached.")
    @GetMapping("/{id}/prices")
    public List<PriceResponse> prices(@PathVariable Long id,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                      @RequestParam(defaultValue = "false") boolean adjusted) {
        return stocks.prices(id, from, to, adjusted);
    }

    @Operation(summary = "Company financial statements, normalised to rupees and also shown in lakhs")
    @GetMapping("/{id}/financials")
    public List<FinancialResponse> financials(@PathVariable Long id) {
        return stocks.financials(id);
    }
}
