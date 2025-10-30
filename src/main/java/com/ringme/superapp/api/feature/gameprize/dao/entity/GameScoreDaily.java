package com.ringme.superapp.api.feature.gameprize.dao.entity;

import lombok.Data;

import java.util.Date;

@Data
public class GameScoreDaily {
    private String id;
    private String msisdn;
    private int score;
    private Date date;
    private String name;
    private String avatar;
    private Integer gender;
    private String language_code;
}
