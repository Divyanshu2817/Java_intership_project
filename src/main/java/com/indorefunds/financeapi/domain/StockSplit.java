package com.indorefunds.financeapi.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "stock_splits")
@Getter @Setter @NoArgsConstructor
public class StockSplit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_id", nullable = false)
    private Stock stock;
    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;
    /** New shares issued per old share, e.g. 2 for a 1:2 split. */
    @Column(nullable = false, precision = 8, scale = 4)
    private BigDecimal ratio;
}
