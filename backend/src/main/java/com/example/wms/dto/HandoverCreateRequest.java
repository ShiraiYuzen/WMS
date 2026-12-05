package com.example.wms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** 创建交接单。handoverUserNo/Name 若传入会被忽略。 */
public class HandoverCreateRequest {
    @NotBlank(message = "请选择承运商")
    private String carrierCode;
    @NotEmpty(message = "请选择要交接的波次")
    private List<String> waveNos;
    private String vehicleNo;
    private String remark;

    public String getCarrierCode() { return carrierCode; }
    public void setCarrierCode(String carrierCode) { this.carrierCode = carrierCode; }
    public List<String> getWaveNos() { return waveNos; }
    public void setWaveNos(List<String> waveNos) { this.waveNos = waveNos; }
    public String getVehicleNo() { return vehicleNo; }
    public void setVehicleNo(String vehicleNo) { this.vehicleNo = vehicleNo; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
