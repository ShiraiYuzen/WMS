package com.example.wms.service;

import com.example.wms.common.AuthContext;
import com.example.wms.common.LoginUser;
import com.example.wms.common.SqlSupport;
import com.example.wms.common.StatusCodes;
import com.example.wms.dto.ReviewDiffItemRequest;
import com.example.wms.dto.ReviewSubmitRequest;
import com.example.wms.service.support.BizNumbers;
import com.example.wms.service.support.OperationLogService;
import com.example.wms.service.support.VoAssembler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewServiceSubmitTest {

    @Mock SqlSupport sql;
    @Mock BizNumbers bizNumbers;
    @Mock VoAssembler voAssembler;
    @Mock OperationLogService operationLogService;
    @Mock PlatformTransactionManager transactionManager;
    @InjectMocks ReviewService reviewService;

    @BeforeEach
    void setAuth() {
        AuthContext.set(new LoginUser("E002", "测试复核员", StatusCodes.Role.REVIEWER, "A"));
    }

    @AfterEach
    void clearAuth() {
        AuthContext.clear();
    }

    private Map<String, Object> waitingReview(int shouldQty) {
        Map<String, Object> review = new HashMap<>();
        review.put("reviewNo", "RV1");
        review.put("status", StatusCodes.Review.WAITING);
        review.put("shouldQty", shouldQty);
        review.put("startTime", "2026-12-05 10:00:00");
        review.put("waveNo", "WV1");
        review.put("orderNo", "SO1");
        review.put("reviewerName", "测试复核员");
        return review;
    }

    private void stubOrderSkus(String... skus) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String s : skus) {
            Map<String, Object> m = new HashMap<>();
            m.put("skuCode", s);
            rows.add(m);
        }
        when(sql.list(contains("order_item"), eq("SO1"))).thenReturn(rows);
    }

    private void stubSuccessfulWrite() {
        // varargs：按实参个数分别 stub（UPDATE 15 参 / INSERT 13 参）
        org.mockito.Mockito.doAnswer(inv -> 1).when(sql).update(
                anyString(),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any());
        org.mockito.Mockito.doAnswer(inv -> 1).when(sql).update(
                anyString(),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any());
        when(sql.count(contains("FROM review WHERE wave_no"), eq("WV1"), eq(StatusCodes.Review.WAITING)))
                .thenReturn(1L); // 还有其他待复核，不触发波次完结
        when(voAssembler.reviewVo("RV1")).thenAnswer(inv -> {
            Map<String, Object> m = new HashMap<>();
            m.put("status", StatusCodes.Review.DIFF);
            return m;
        });
    }

    @Test
    void submitRejectsPassWhenQtyDiffersAndNoDiffItems() {
        when(sql.one(contains("review"), eq("RV1"))).thenReturn(waitingReview(9));

        ReviewSubmitRequest body = new ReviewSubmitRequest();
        body.setReviewNo("RV1");
        body.setActualQty(0);
        body.setDiffItems(Collections.emptyList());

        assertThatThrownBy(() -> reviewService.submit(body))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("实盘与应盘差")
                .hasMessageContaining("请登记差异明细");

        verify(sql, never()).update(startsWith("UPDATE review SET"), ArgumentMatchers.<Object>any());
    }

    @Test
    void submitAcceptsOverAsDiffWhenQtyGapZero() {
        when(sql.one(contains("review"), eq("RV1"))).thenReturn(waitingReview(15));
        stubOrderSkus("SKU_A");
        stubSuccessfulWrite();

        ReviewDiffItemRequest over = new ReviewDiffItemRequest();
        over.setSkuCode("SKU_EXTRA");
        over.setSkuName("多货");
        over.setDiffType("OVER");
        over.setShouldQty(0);
        over.setActualQty(1);

        ReviewSubmitRequest body = new ReviewSubmitRequest();
        body.setReviewNo("RV1");
        body.setActualQty(15);
        body.setDiffItems(List.of(over));

        Map<String, Object> result = reviewService.submit(body);
        assertThat(result.get("status")).isEqualTo(StatusCodes.Review.DIFF);
        // 生产路径已写入复核结果与差异行（varargs stub 见 stubSuccessfulWrite）
        org.mockito.Mockito.verify(sql, atLeastOnce()).update(
                startsWith("UPDATE review SET"),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any());
    }

    @Test
    void submitAcceptsWrongSkuAsDiff() {
        when(sql.one(contains("review"), eq("RV1"))).thenReturn(waitingReview(2));
        stubOrderSkus("SKU_ORIG");
        stubSuccessfulWrite();

        ReviewDiffItemRequest shortItem = new ReviewDiffItemRequest();
        shortItem.setSkuCode("SKU_ORIG");
        shortItem.setDiffType("SHORT");
        shortItem.setShouldQty(2);
        shortItem.setActualQty(0);

        ReviewDiffItemRequest wrong = new ReviewDiffItemRequest();
        wrong.setSkuCode("SKU_WRONG");
        wrong.setDiffType("WRONG_SKU");
        wrong.setShouldQty(2);
        wrong.setActualQty(0);

        ReviewSubmitRequest body = new ReviewSubmitRequest();
        body.setReviewNo("RV1");
        body.setActualQty(0);
        body.setDiffItems(List.of(shortItem, wrong));

        Map<String, Object> result = reviewService.submit(body);
        assertThat(result.get("status")).isEqualTo(StatusCodes.Review.DIFF);
        org.mockito.Mockito.verify(sql, atLeastOnce()).update(
                startsWith("UPDATE review SET"),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any());
    }
}
