package com.ringme.superapp.api.feature.luckywheel.dao.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LuckyWheelInfo {
    private Long id;
    private String msisdn;
    private Integer turnFree;
    private Integer turnExtra;
    private Date dayOfTurn;
    private String unprocessedMission;
    private Date unprocessedMissionDate;
    private Integer quotaTask;
    private Integer turnPaid;
    private Date updatedAt;
}
