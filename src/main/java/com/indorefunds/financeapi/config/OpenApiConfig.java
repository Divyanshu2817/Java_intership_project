package com.indorefunds.financeapi.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Finance REST API",
        version = "1.0.0",
        description = "Customers, loans & EMI schedules, stock prices (raw and split-adjusted), company financials and portfolios "
                + "for a fictional Indore mutual fund distributor. Use POST /api/auth/login, then click Authorize and paste the token."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
