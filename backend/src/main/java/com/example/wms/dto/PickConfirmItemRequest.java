package com.example.wms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class PickConfirmItemRequest {
    @NotNull(message = "拣货明细ID不能为空")
    @Min(value = 1, message = "拣货明细ID必须大于0")
    private Long itemId;
    @Min(value = 0, message = "实拣数量不能为负数")
    private Integer actualQty;
    private String remark;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public Integer getActualQty() { return actualQty; }
    public void setActualQty(Integer actualQty) { this.actualQty = actualQty; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
