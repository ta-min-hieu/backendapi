package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Mission {
    private String missionTitle;
    private int maximum_progress;
    private int current_progress;
    private String start_color;
    private String encenter_color;
    private String end_color;
    private ButtonMission buttonMission;
}
