package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class HomeCategory {
    private int id;
    private String category;
    private int priority;
}
