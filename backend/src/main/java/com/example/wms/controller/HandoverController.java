package com.example.wms.controller;

import com.example.wms.common.RequireRole;
import com.example.wms.dto.ApiResult;
import com.example.wms.dto.HandoverConfirmRequest;
import com.example.wms.dto.HandoverCreateRequest;
import com.example.wms.dto.PageResult;
import com.example.wms.service.HandoverService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/handover")
public class HandoverController {

    private final HandoverService handoverService;

    public HandoverController(HandoverService handoverService) {
        this.handoverService = handoverService;
    }

    /**
     * 已复核、待出库交接的波次。
     * 新路径：/awaiting-handover-waves；旧路径 /reviewable-waves 仍可用（兼容别名）。
     */
    @RequireRole({"ADMIN", "REVIEWER"})
    @GetMapping({"/awaiting-handover-waves", "/reviewable-waves"})
    public ApiResult<List<Map<String, Object>>> awaitingHandoverWaves(
            @RequestParam(required = false) String carrierCode) {
        return ApiResult.ok(handoverService.awaitingHandoverWaves(carrierCode));
    }

    @RequireRole({"ADMIN", "REVIEWER"})
    @PostMapping("/create")
    public ApiResult<Map<String, Object>> create(@RequestBody @Valid HandoverCreateRequest body) {
        return ApiResult.ok(handoverService.create(body));
    }

    @RequireRole({"ADMIN", "REVIEWER"})
    @PostMapping("/confirm")
    public ApiResult<Map<String, Object>> confirm(@RequestBody @Valid HandoverConfirmRequest body) {
        return ApiResult.ok(handoverService.confirm(body));
    }

    @GetMapping("/page")
    public ApiResult<PageResult<Map<String, Object>>> page(
            @RequestParam(required = false) String handoverNo,
            @RequestParam(required = false) String carrierCode,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResult.ok(handoverService.page(handoverNo, carrierCode, status, pageNum, pageSize));
    }
}
