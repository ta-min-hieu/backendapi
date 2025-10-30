package com.ringme.superapp.api.queue.dto;

import lombok.Data;

@Data
public class RegisterPackageLog {
    private String msisdn;
    private String receiver;
    private String package_type;
    private String package_name;
    private String payment_method;
    private String transactionId;
    private String status;
    private String desc;
    private String error_code;
    private String transactionId_lumicash;
    private String amount;
    private String amount_init;
    private String fail_step;
    private String created_at;
}
