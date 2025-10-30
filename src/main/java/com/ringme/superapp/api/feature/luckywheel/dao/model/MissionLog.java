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
public class MissionLog {
    private Long id;
    private String msisdn;
    private Long missionId;
    private Integer timeOfExecution;
    private Integer amount;
    private Integer status; //0 lỗi, 1 ko lỗi
    private String note;
    private Date createdAt;
}
