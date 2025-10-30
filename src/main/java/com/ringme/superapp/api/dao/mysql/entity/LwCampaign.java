package com.ringme.superapp.api.dao.mysql.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LwCampaign {
    private Long id;
    private String name;
    private Date startDate;
    private Date endDate;
    private Date lottFromDate;
    private Date lottToDate;
    private Integer lottPointIncr;
    private Integer lottRewardMission;
    private Integer lottRewardRevenue;
    private Integer bigRewardMission;
    private Integer freeTurnDaily;
}
