package com.example.wms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ShortageHandleRequest {
    @NotNull(message = "缺货单ID不能为空")
    @Min(value = 1, message = "缺货单ID必须大于0")
    private Long id;
    @NotBlank(message = "处理方式不能为空")
    private String handleType;
    private String handleRemark;
    private String substituteSkuCode;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getHandleType() { return handleType; }
    public void setHandleType(String handleType) { this.handleType = handleType; }
    public String getHandleRemark() { return handleRemark; }
    public void setHandleRemark(String handleRemark) { this.handleRemark = handleRemark; }
    public String getSubstituteSkuCode() { return substituteSkuCode; }
    public void setSubstituteSkuCode(String substituteSkuCode) { this.substituteSkuCode = substituteSkuCode; }
}
