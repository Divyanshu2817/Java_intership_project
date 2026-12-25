package com.indorefunds.financeapi.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "stocks")
@Getter @Setter @NoArgsConstructor
public class Stock {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 20)
    private String symbol;
    @Column(name = "company_name", nullable = false, length = 120)
    private String companyName;
    @Column(nullable = false, length = 60)
    private String sector;
}
