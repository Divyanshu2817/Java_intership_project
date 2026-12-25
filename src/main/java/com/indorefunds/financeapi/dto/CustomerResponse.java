package com.indorefunds.financeapi.dto;

import com.indorefunds.financeapi.domain.Customer;
import java.time.LocalDateTime;

public record CustomerResponse(Long id, String fullName, String email, String phone, String city, String pan, LocalDateTime createdAt) {
    public static CustomerResponse from(Customer c) {
        return new CustomerResponse(c.getId(), c.getFullName(), c.getEmail(), c.getPhone(), c.getCity(), maskPan(c.getPan()), c.getCreatedAt());
    }

    /** PAN is personal data: only the last 4 characters are returned. */
    static String maskPan(String pan) {
        return pan == null ? null : "******" + pan.substring(6);
    }
}
