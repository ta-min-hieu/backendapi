package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class LumicashUser {
    private String msisdn;
    private String username;
    private String token;
    private String iat;
    private String exp;
    private String idNumber;
    private int actived;
    private String accountId;
    private String accountName;
    private String accountCode;
    private String roleId;
}
