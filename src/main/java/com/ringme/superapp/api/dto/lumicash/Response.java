package com.ringme.superapp.api.dto.lumicash;

import lombok.Data;

@Data
public class Response {
    private String ResponseCode;
    private String ResponseMessage;
    private String RequestId;
    private String TransCode;
    private String TransDate;
    private Double TransAmount;
    private Double TransFee;
}
