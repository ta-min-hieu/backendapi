package com.ringme.superapp.web.dto.payment;

import lombok.Data;

@Data
public class Payment1StepDto {
    private String RequestId;
    private String PartnerCode;
    private String ServiceCode;
    private String FromPhoneNumber;
    private String ToPhoneNumber;
    private String Amount;
    private String ActionType;
    private String PaymentCode;
    private String TransactionId;
    private String CreatedDate;
    private String Description;
    private String Signature;
    private String TransType;
}
