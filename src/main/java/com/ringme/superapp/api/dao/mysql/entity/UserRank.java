package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class UserRank {
    private String msisdn;
    private int score;
    private int rank;
}
