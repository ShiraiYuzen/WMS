package com.example.wms.dto;

public class ReviewDiffItemRequest {
    private String skuCode;
    private String skuName;
    private String diffType;
    private Integer shouldQty;
    private Integer actualQty;
    private Integer diffQty;
    private String responsibleStage;
    private String responsibleNo;
    private String remark;

    public String getSkuCode() { return skuCode; }
    public void setSkuCode(String skuCode) { this.skuCode = skuCode; }
    public String getSkuName() { return skuName; }
    public void setSkuName(String skuName) { this.skuName = skuName; }
    public String getDiffType() { return diffType; }
    public void setDiffType(String diffType) { this.diffType = diffType; }
    public Integer getShouldQty() { return shouldQty; }
    public void setShouldQty(Integer shouldQty) { this.shouldQty = shouldQty; }
    public Integer getActualQty() { return actualQty; }
    public void setActualQty(Integer actualQty) { this.actualQty = actualQty; }
    public Integer getDiffQty() { return diffQty; }
    public void setDiffQty(Integer diffQty) { this.diffQty = diffQty; }
    public String getResponsibleStage() { return responsibleStage; }
    public void setResponsibleStage(String responsibleStage) { this.responsibleStage = responsibleStage; }
    public String getResponsibleNo() { return responsibleNo; }
    public void setResponsibleNo(String responsibleNo) { this.responsibleNo = responsibleNo; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
