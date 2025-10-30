package com.ringme.superapp.api.dto.payment;

import lombok.Data;

@Data
public class MiniappRewardDto {
    private int partnerId;
    private int appId;
    private String transactionId;
    private String DesMobile;
    private String TransAmount;
    private String Content;
    private String Description;
    private long timestamp;
    private String signature;

    public double getTransAmountDouble() {
        return Double.parseDouble(TransAmount);
    }
}
