package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class OASetupEntity {

    private String id;
    private String msisdn;
    private String oa_id;
    private String status;
}
