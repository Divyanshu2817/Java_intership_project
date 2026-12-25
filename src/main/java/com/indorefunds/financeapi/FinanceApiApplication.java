package com.indorefunds.financeapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class FinanceApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(FinanceApiApplication.class, args);
    }
}
