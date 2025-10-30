package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "button_mission")
public class ButtonMission {
    private int id ;
    private String buttonName;
    private String url;
    private String deeplink;
    private boolean enable;
}
