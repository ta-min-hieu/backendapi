package com.ringme.superapp.web.dto.payment;

import lombok.Data;

@Data
public class ResponseConfOtpDto {
    private String ResponseCode; // Mã kết quả
    private String ResponseMessage; // Mô tả kết quả
}
