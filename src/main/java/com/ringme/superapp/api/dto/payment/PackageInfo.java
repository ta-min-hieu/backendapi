package com.ringme.superapp.api.dto.payment;

import lombok.Data;

import java.util.Date;

@Data
public class PackageInfo {
    private int miniappId;
    private String miniappName;
    private String miniappIcon;
    private String packageCode;
    private Double price;
    private Date registrationAt;
    private Date expiredAt;
    private Integer status;
    private String describe;
    private Integer type;
    private Integer partnerId;
}
