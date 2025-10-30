package com.ringme.superapp.api.dto.vas;

import lombok.Data;

@Data
public class Package {
    private String id;
    private String saTelServiceId;
    private String status;
    private String title;
    private String code;
    private String price;
    private String unit;
    private String validity;
    private String validityUnit;
    private String createTime;
    private String updateTime;
    private String pkgVal;
    private String pkgValUnit;
    private String refCode;
    private String groupCode;
    private Boolean registered;
    private String extraInfo;

    private String serviceCode;
    private String shortName;
    private String description;
    private String url;
}
