package com.example.wms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class PickReportShortageRequest {
    @NotNull(message = "拣货明细ID不能为空")
    @Min(value = 1, message = "拣货明细ID必须大于0")
    private Long itemId;
    @Min(value = 1, message = "缺货数量必须大于0")
    private Integer shortageQty;
    private String reason;
    private String remark;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public Integer getShortageQty() { return shortageQty; }
    public void setShortageQty(Integer shortageQty) { this.shortageQty = shortageQty; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
