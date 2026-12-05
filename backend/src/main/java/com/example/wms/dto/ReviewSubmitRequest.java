package com.example.wms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

/** 提交复核。reviewerNo/reviewerName 若传入会被忽略，操作人取自会话。 */
public class ReviewSubmitRequest {
    @NotBlank(message = "复核单号不能为空")
    private String reviewNo;
    @Min(value = 0, message = "实盘数量不能为负数")
    private Integer actualQty;
    private String packMaterial;
    @Min(value = 0, message = "包裹数不能为负数")
    private Integer packageCount;
    private Double weight;
    private String remark;
    @Valid
    private List<ReviewDiffItemRequest> diffItems;

    public String getReviewNo() { return reviewNo; }
    public void setReviewNo(String reviewNo) { this.reviewNo = reviewNo; }
    public Integer getActualQty() { return actualQty; }
    public void setActualQty(Integer actualQty) { this.actualQty = actualQty; }
    public String getPackMaterial() { return packMaterial; }
    public void setPackMaterial(String packMaterial) { this.packMaterial = packMaterial; }
    public Integer getPackageCount() { return packageCount; }
    public void setPackageCount(Integer packageCount) { this.packageCount = packageCount; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public List<ReviewDiffItemRequest> getDiffItems() { return diffItems; }
    public void setDiffItems(List<ReviewDiffItemRequest> diffItems) { this.diffItems = diffItems; }
}
