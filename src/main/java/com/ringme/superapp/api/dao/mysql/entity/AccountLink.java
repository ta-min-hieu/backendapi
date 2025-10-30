package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

import java.util.Date;

@Data
public class AccountLink {
    private Long id;
    private String username;
    private String linkedUsername;
    private Date createdAt;
}
