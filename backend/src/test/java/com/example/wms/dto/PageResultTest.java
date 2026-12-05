package com.example.wms.dto;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 直接调用生产类 PageResult，避免镜像测试。 */
class PageResultTest {

    @Test
    void clampsZeroAndNegativePageParams() {
        PageResult<String> r = new PageResult<>(List.of("a"), 10, 0, 0);
        assertThat(r.getPageNum()).isEqualTo(1);
        assertThat(r.getPageSize()).isEqualTo(1);
        assertThat(r.getPages()).isEqualTo(10);

        PageResult<String> neg = new PageResult<>(List.of("a"), 30, -3, -5);
        assertThat(neg.getPageNum()).isEqualTo(1);
        assertThat(neg.getPageSize()).isEqualTo(1);
        assertThat(neg.getPages()).isEqualTo(30);
    }

    @Test
    void capsPageSizeAt200() {
        PageResult<String> r = new PageResult<>(List.of(), 1000, 1, 999999);
        assertThat(r.getPageSize()).isEqualTo(200);
        assertThat(r.getPages()).isEqualTo(5);
    }

    @Test
    void clampHelpersMatchConstructor() {
        assertThat(PageResult.clampPageNum(0)).isEqualTo(1);
        assertThat(PageResult.clampPageSize(0)).isEqualTo(1);
        assertThat(PageResult.clampPageSize(500)).isEqualTo(200);
    }
}
