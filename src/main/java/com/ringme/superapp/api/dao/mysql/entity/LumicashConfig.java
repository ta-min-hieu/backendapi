package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class LumicashConfig {
    private int id;
    private String type;
    private String value;
    private String unit;
}
