package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;

@Data
public class GameRewardConfig {
    private int rank;
    private String type;
    private int value;
    private String message_in;
    private String message_en;
}
