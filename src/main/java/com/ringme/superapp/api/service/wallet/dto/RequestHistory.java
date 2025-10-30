package com.ringme.superapp.api.service.wallet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RequestHistory {
    private String msisdn;
    private String roleId;
    private String fromDate;
    private String toDate;
    private String page;
    private String status;
    //private String processCode;
    private String pageSize;



}
