package com.ringme.superapp.api.feature.luckywheel.dao.model;

import lombok.Data;

@Data
public class Package {
    private int id;
    private String code;
    private String name;
    private String desc;
    private double price;
    private int status;
    private int sms;
    private int type;
    private int turn;
    private String icon;
    private Integer owned;
    private Integer renew;
}
