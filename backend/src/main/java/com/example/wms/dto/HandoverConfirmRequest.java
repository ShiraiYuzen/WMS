package com.example.wms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class HandoverConfirmRequest {
    @NotBlank(message = "交接单号不能为空")
    private String handoverNo;
    private String receiveName;
    @Min(value = 0, message = "实际包数不能为负数")
    private Integer actualPackageCount;
    private Boolean rejected;
    private String remark;

    public String getHandoverNo() { return handoverNo; }
    public void setHandoverNo(String handoverNo) { this.handoverNo = handoverNo; }
    public String getReceiveName() { return receiveName; }
    public void setReceiveName(String receiveName) { this.receiveName = receiveName; }
    public Integer getActualPackageCount() { return actualPackageCount; }
    public void setActualPackageCount(Integer actualPackageCount) { this.actualPackageCount = actualPackageCount; }
    public Boolean getRejected() { return rejected; }
    public void setRejected(Boolean rejected) { this.rejected = rejected; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
