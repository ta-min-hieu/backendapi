package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class Users_Login {
    private String id;
    private String username;
    private String password;
    private String device_id;
    private String otp;
    private int is_register;
}
