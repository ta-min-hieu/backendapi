package com.ringme.superapp.api.service.wallet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentTopUp {
    private String msisdn;
    private String roleId;
    private String amount;
    private String pin;
    private String otp;
}
