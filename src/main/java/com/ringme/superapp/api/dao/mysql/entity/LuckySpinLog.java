package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class LuckySpinLog {
    private int id;
    private String msisdn;
    private String reward_key;
    private String reward_id;
    private String reward_type;
    private String reward_name;
    private int turn_remain;
    private String note;
    private String spin_day;
    private int status;
    private String icon;
    private String button_text;
}
