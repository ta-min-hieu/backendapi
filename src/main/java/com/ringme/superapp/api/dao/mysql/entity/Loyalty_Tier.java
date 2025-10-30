package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class Loyalty_Tier {
    private String id;
    private String tier;
    private String min_point;
    private String max_point;
    private String content;
}
