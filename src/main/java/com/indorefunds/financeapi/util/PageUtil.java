package com.indorefunds.financeapi.util;

import com.indorefunds.financeapi.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class PageUtil {
    public static final int MAX_PAGE_SIZE = 100;

    private PageUtil() {}

    /** Builds a safe Pageable: size is capped and only whitelisted sort fields are accepted (prevents sort-injection). */
    public static Pageable of(int page, int size, String sortBy, String dir, Set<String> allowedSort) {
        if (page < 0) throw new BadRequestException("page must be >= 0");
        if (size < 1) throw new BadRequestException("size must be >= 1");
        if (!allowedSort.contains(sortBy)) {
            throw new BadRequestException("Unsupported sortBy. Allowed: " + String.join(", ", allowedSort));
        }
        if (!"asc".equalsIgnoreCase(dir) && !"desc".equalsIgnoreCase(dir)) {
            throw new BadRequestException("dir must be asc or desc");
        }
        Sort.Direction direction = "desc".equalsIgnoreCase(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE), Sort.by(direction, sortBy));
    }
}
