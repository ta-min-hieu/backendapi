package com.ringme.superapp.web.dto.payment;

import lombok.Data;

@Data
public class ConfirmOtpDto {
    private int partnerId;
    private String lang;
    private String data;
    private int otp1;
    private int otp2;
    private int otp3;
    private int otp4;
    private int otp5;
    private int otp6;

    private PlainDto plain; // dùng cho api
}
