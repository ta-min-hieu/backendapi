package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "dailyquest_image")
public class DailyquestImage {
    private String key ;
    private String name ;
    private String img;
    private String width;
    private String height;
}
