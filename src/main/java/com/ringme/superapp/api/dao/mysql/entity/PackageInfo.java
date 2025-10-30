package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class PackageInfo {
    public String packageName;
    public String bonus;
    public String expired;
    public String desc;
}
