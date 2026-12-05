package com.example.wms.dto;

import jakarta.validation.constraints.NotBlank;

/** 波次指派拣货员。operatorNo/operatorName 若传入会被忽略。 */
public class WaveAssignRequest {
    @NotBlank(message = "波次号不能为空")
    private String waveNo;
    @NotBlank(message = "拣货员不能为空")
    private String pickerNo;

    public String getWaveNo() { return waveNo; }
    public void setWaveNo(String waveNo) { this.waveNo = waveNo; }
    public String getPickerNo() { return pickerNo; }
    public void setPickerNo(String pickerNo) { this.pickerNo = pickerNo; }
}
