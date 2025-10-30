package com.ringme.superapp.web.dto.payment;

import lombok.Data;

@Data
public class PaymentRequestResultDto {
    private String logo;
    private String img;
    private String iconName;
    private String iconDesc;
    private String btnName;
    private int partnerId;
    private String viewReturnUrl;
    private String lang;
    private String data;

    private PlainDto plain;
    private String userPhone;
}
