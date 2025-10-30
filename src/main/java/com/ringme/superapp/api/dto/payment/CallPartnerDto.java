package com.ringme.superapp.api.dto.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class CallPartnerDto {
    private String transaction;
    private Integer type;
    private String saUser;
    @JsonProperty("package")
    private String packageCode;
    private Integer appId;
    private Double amount;
    private Integer status;
    private Long time;
    private String detail;

    private int partnerId;
}
