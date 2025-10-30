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
public class MissionDetail {
    private Long id;
    private String msisdn;
    private Long missionId;
    private Integer timeOfExecution;
    private Integer timeAchieved;
    private Integer sumSpins;
    private Integer status;
    private Date date;
}
