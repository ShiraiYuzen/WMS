package com.example.wms.service;

import com.example.wms.common.AuthContext;
import com.example.wms.common.LoginUser;
import com.example.wms.common.SqlSupport;
import com.example.wms.common.StatusCodes;
import com.example.wms.service.support.BizNumbers;
import com.example.wms.service.support.OperationLogService;
import com.example.wms.service.support.VoAssembler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PickServiceFinishTest {

    @Mock SqlSupport sql;
    @Mock BizNumbers bizNumbers;
    @Mock VoAssembler voAssembler;
    @Mock OperationLogService operationLogService;
    @Mock PlatformTransactionManager transactionManager;
    @InjectMocks PickService pickService;

    @BeforeEach
    void setAuth() {
        AuthContext.set(new LoginUser("E001", "测试拣货员", StatusCodes.Role.PICKER, "A"));
    }

    @AfterEach
    void clearAuth() {
        AuthContext.clear();
    }

    private Map<String, Object> pickingTask() {
        Map<String, Object> task = new HashMap<>();
        task.put("taskNo", "PK1");
        task.put("status", StatusCodes.PickTask.PICKING);
        task.put("pickerNo", "E001");
        task.put("startTime", "2026-12-05 10:00:00");
        task.put("shortageQty", 0);
        task.put("shouldQty", 9);
        task.put("actualQty", 8);
        task.put("waveNo", "WV1");
        return task;
    }

    @Test
    void finishRejectedWhenPendingItemsRemain() {
        when(sql.one(contains("pick_task"), eq("PK1"))).thenReturn(pickingTask());
        when(sql.count(contains("actual_qty < should_qty"), eq("PK1"))).thenReturn(4L);

        assertThatThrownBy(() -> pickService.finish("PK1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("还有 4 行未拣完或未报缺货");

        verify(sql, never()).update(contains("finish_time"), any(), any(), any(), any(), any());
    }

    @Test
    void finishRejectedWhenPartialWithoutShortage() {
        when(sql.one(contains("pick_task"), eq("PK1"))).thenReturn(pickingTask());
        // PARTIAL: actual < should, shortage=0 → unfinished count 1
        when(sql.count(contains("actual_qty < should_qty"), eq("PK1"))).thenReturn(1L);

        assertThatThrownBy(() -> pickService.finish("PK1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("未拣完或未报缺货");

        verify(sql, never()).update(contains("finish_time"), any(), any(), any(), any(), any());
    }
}
