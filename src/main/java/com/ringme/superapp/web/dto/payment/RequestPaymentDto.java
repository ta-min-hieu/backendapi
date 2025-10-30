package com.ringme.superapp.web.dto.payment;

import lombok.Data;

@Data
public class RequestPaymentDto {
    private String responseCode;
    private String responseMessage;
    private String transactionId;
    private String responseUrl;
}
