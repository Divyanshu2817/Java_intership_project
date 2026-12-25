package com.indorefunds.financeapi.unit;

import com.indorefunds.financeapi.exception.BadRequestException;
import com.indorefunds.financeapi.util.PageUtil;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageUtilTest {
    private static final Set<String> ALLOWED = Set.of("id", "name");

    @Test
    void capsPageSizeAndAppliesSort() {
        Pageable p = PageUtil.of(2, 5000, "name", "desc", ALLOWED);
        assertThat(p.getPageSize()).isEqualTo(PageUtil.MAX_PAGE_SIZE);
        assertThat(p.getPageNumber()).isEqualTo(2);
        assertThat(p.getSort().getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void rejectsUnknownSortFieldNegativePageAndBadDirection() {
        assertThatThrownBy(() -> PageUtil.of(0, 10, "password", "asc", ALLOWED)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PageUtil.of(-1, 10, "id", "asc", ALLOWED)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PageUtil.of(0, 0, "id", "asc", ALLOWED)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PageUtil.of(0, 10, "id", "sideways", ALLOWED)).isInstanceOf(BadRequestException.class);
    }
}
