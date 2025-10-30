package com.ringme.superapp.api.service.wallet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentRequest {
    private String fromMsisdn;
    private String fromRoleId;
    private String toMsisdn;
    private String toRoleId;
    private String content;
    private String amount;
    private String pin;
    private String otp;
}
