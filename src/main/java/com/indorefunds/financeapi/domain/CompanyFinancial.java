package com.indorefunds.financeapi.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "company_financials")
@Getter @Setter @NoArgsConstructor
public class CompanyFinancial {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_id", nullable = false)
    private Stock stock;
    @Column(name = "fiscal_year", nullable = false)
    private int fiscalYear;
    /** Always stored normalised to rupees (source data mixes lakh / crore / rupees). */
    @Column(name = "revenue_inr", nullable = false, precision = 20, scale = 2)
    private BigDecimal revenueInr;
    @Column(name = "net_profit_inr", nullable = false, precision = 20, scale = 2)
    private BigDecimal netProfitInr;
}
