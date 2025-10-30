package com.ringme.superapp.api.dao.mysql.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UsersLumicare {
    private String username; // số điện thoại
    private String password;
    private String token;
    private Integer active; // 1: đã login > 1 lần, 0: sinh pass chưa login, 2: deactive
    private String name; // nick name
    private String clientType; // loại client
    private Integer gender;
    private Date birthday;
    private String revision;
    private String appVersion;
    private String osVersion;
    private String domain;
    private String deviceName;
    private Integer activeCount;
    private String deviceId;
    private String languageCode = "vi";
    private String countryCode = "VN";
    private String note;
    private String pushId;

    public UsersLumicare(User user, String token) {
        username = user.getUsername();
        password = user.getPassword();
        clientType = user.getClient_type();
        gender = user.getGender();
        birthday = user.getBirthday();
        revision = user.getRevision();
        appVersion = user.getApp_version();
        osVersion = user.getOs_version();
        deviceName = user.getDeviceName();
        deviceId = user.getDevice_id();
        languageCode = user.getLanguageCode();
        countryCode = user.getCountryCode();
        this.token = token;
        active = 1;
    }

    public String getName() {
        if(name == null || name.isEmpty())
            return "No name";
        return name;
    }
}
