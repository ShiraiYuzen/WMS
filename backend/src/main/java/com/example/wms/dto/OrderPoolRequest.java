package com.example.wms.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class OrderPoolRequest {
    @NotEmpty(message = "请选择要汇聚的订单")
    private List<String> orderNos;

    public List<String> getOrderNos() { return orderNos; }
    public void setOrderNos(List<String> orderNos) { this.orderNos = orderNos; }
}
