package com.ringme.superapp.api.feature.luckywheel.dao.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VasPackage {
    private String vasType;
    private String msisdn;
    private Date receiveTime;
    private String command;
    private Integer amount;
    private int turn;
    private String note;
}
