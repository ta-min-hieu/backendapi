package com.ringme.superapp.web.dto.payment;

import lombok.Data;

@Data
public class DataDto {
    private String partnerId;
    private String userId;
    private String userPhone;
    private String type;
    private String transactionId;
}
