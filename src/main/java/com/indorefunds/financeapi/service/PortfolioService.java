package com.indorefunds.financeapi.service;

import com.indorefunds.financeapi.domain.Customer;
import com.indorefunds.financeapi.domain.Holding;
import com.indorefunds.financeapi.domain.Stock;
import com.indorefunds.financeapi.domain.StockPrice;
import com.indorefunds.financeapi.dto.HoldingRequest;
import com.indorefunds.financeapi.dto.HoldingView;
import com.indorefunds.financeapi.dto.PortfolioResponse;
import com.indorefunds.financeapi.exception.ResourceNotFoundException;
import com.indorefunds.financeapi.repository.CustomerRepository;
import com.indorefunds.financeapi.repository.HoldingRepository;
import com.indorefunds.financeapi.repository.StockPriceRepository;
import com.indorefunds.financeapi.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PortfolioService {
    private final HoldingRepository holdings;
    private final CustomerRepository customers;
    private final StockRepository stocks;
    private final StockPriceRepository prices;

    /** Records a buy. Buying more of a stock the customer already holds updates the weighted average price. */
    @Transactional
    public HoldingView addHolding(Long customerId, HoldingRequest req) {
        Customer customer = customers.findById(customerId).orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
        Stock stock = stocks.findById(req.stockId()).orElseThrow(() -> new ResourceNotFoundException("Stock", req.stockId()));
        Holding h = holdings.findByCustomerIdAndStockId(customerId, stock.getId()).orElse(null);
        if (h == null) {
            h = new Holding();
            h.setCustomer(customer);
            h.setStock(stock);
            h.setQuantity(req.quantity());
            h.setAvgBuyPrice(req.buyPrice().setScale(4, RoundingMode.HALF_UP));
        } else {
            BigDecimal oldCost = h.getAvgBuyPrice().multiply(BigDecimal.valueOf(h.getQuantity()));
            BigDecimal newCost = req.buyPrice().multiply(BigDecimal.valueOf(req.quantity()));
            long totalQty = h.getQuantity() + req.quantity();
            h.setAvgBuyPrice(oldCost.add(newCost).divide(BigDecimal.valueOf(totalQty), 4, RoundingMode.HALF_UP));
            h.setQuantity(totalQty);
        }
        return toView(holdings.save(h));
    }

    @Transactional(readOnly = true)
    public PortfolioResponse portfolio(Long customerId) {
        Customer customer = customers.findById(customerId).orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
        List<HoldingView> views = holdings.findByCustomerId(customerId).stream().map(this::toView).toList();
        BigDecimal invested = views.stream().map(HoldingView::investedValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal current = views.stream().map(HoldingView::currentValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PortfolioResponse(customerId, customer.getFullName(), invested, current, current.subtract(invested), views);
    }

    private HoldingView toView(Holding h) {
        Stock s = h.getStock();
        BigDecimal last = prices.findFirstByStockIdOrderByTradeDateDesc(s.getId()).map(StockPrice::getClosePrice).orElse(h.getAvgBuyPrice());
        BigDecimal qty = BigDecimal.valueOf(h.getQuantity());
        BigDecimal invested = h.getAvgBuyPrice().multiply(qty).setScale(2, RoundingMode.HALF_UP);
        BigDecimal current = last.multiply(qty).setScale(2, RoundingMode.HALF_UP);
        return new HoldingView(s.getId(), s.getSymbol(), s.getCompanyName(), h.getQuantity(), h.getAvgBuyPrice(), last,
                invested, current, current.subtract(invested));
    }
}
