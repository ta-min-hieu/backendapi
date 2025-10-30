package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "dailyquest_text")
@Getter
@Setter
public class DailyquestText {
    private String id ;
    private String detail;
    private String color;
    private String size;
}
