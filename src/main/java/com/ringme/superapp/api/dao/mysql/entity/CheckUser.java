package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CheckUser {
    private String msisdn;
    private String startDate;
    private String endDate;
}
