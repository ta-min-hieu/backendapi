package com.ringme.superapp.api.dao.mysql.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VasRegEntity {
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
    private String fail_step;
    private String created_at;
    private String amount_init;
}
