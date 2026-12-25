package com.indorefunds.financeapi.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "stock_prices")
@Getter @Setter @NoArgsConstructor
public class StockPrice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_id", nullable = false)
    private Stock stock;
    @Column(name = "trade_date", nullable = false)
    private LocalDate tradeDate;
    /** Raw close price exactly as recorded (NOT adjusted for splits). */
    @Column(name = "close_price", nullable = false, precision = 15, scale = 4)
    private BigDecimal closePrice;
}
