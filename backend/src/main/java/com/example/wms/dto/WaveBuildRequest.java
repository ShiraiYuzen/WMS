package com.example.wms.dto;

import jakarta.validation.constraints.Min;

import java.util.List;

/**
 * 波次预览 / 生成共用请求体。
 * 字段名与前端 genForm JSON 对齐；creatorNo/creatorName 若传入会被忽略，操作人取自会话。
 * orderNos 可选：空 / 省略表示对全部 POOLED 订单生成（见 api-contract）。
 */
public class WaveBuildRequest {
    private String strategy;
    private List<String> orderNos;
    private Boolean autoAssign;
    private String namePrefix;
    @Min(value = 1, message = "每波最大订单数必须大于0")
    private Integer maxOrdersPerWave;
    @Min(value = 1, message = "每波最大SKU数必须大于0")
    private Integer maxSkusPerWave;
    @Min(value = 1, message = "每波最大件数必须大于0")
    private Integer maxQtyPerWave;

    public String getStrategy() { return strategy; }
    public void setStrategy(String strategy) { this.strategy = strategy; }
    public List<String> getOrderNos() { return orderNos; }
    public void setOrderNos(List<String> orderNos) { this.orderNos = orderNos; }
    public Boolean getAutoAssign() { return autoAssign; }
    public void setAutoAssign(Boolean autoAssign) { this.autoAssign = autoAssign; }
    public String getNamePrefix() { return namePrefix; }
    public void setNamePrefix(String namePrefix) { this.namePrefix = namePrefix; }
    public Integer getMaxOrdersPerWave() { return maxOrdersPerWave; }
    public void setMaxOrdersPerWave(Integer maxOrdersPerWave) { this.maxOrdersPerWave = maxOrdersPerWave; }
    public Integer getMaxSkusPerWave() { return maxSkusPerWave; }
    public void setMaxSkusPerWave(Integer maxSkusPerWave) { this.maxSkusPerWave = maxSkusPerWave; }
    public Integer getMaxQtyPerWave() { return maxQtyPerWave; }
    public void setMaxQtyPerWave(Integer maxQtyPerWave) { this.maxQtyPerWave = maxQtyPerWave; }
}
