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
public class Mission {
    private Long id;
    private String nameCode;
    private String name;
    private String description;
    private Integer typeMission; //1: Một lần | 2: Hằng này
    private Integer valueReceived;
    private String typeValueReceived;
    private Integer timeToAchieve;
    private String icon;
    private String deeplink;
    private boolean isActive;
    private boolean isDelete;
    private Date createdAt;
    private Date updatedAt;
}
