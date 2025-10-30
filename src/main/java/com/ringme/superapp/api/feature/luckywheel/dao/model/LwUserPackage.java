package com.ringme.superapp.api.feature.luckywheel.dao.model;

import lombok.Builder;
import lombok.Data;

import java.util.Date;

@Data
@Builder
public class LwUserPackage {
    private Long id;
    private String msisdn;
    private String packageCode;
    private Integer status;
    private Date createdAt;
    private Date updatedAt;
    private Date expiredAt;
}
