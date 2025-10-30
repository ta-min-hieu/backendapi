package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;


@Getter
@Setter
@Document(collection = "dailyquest_user")
public class DailyQuestUser {
    private String msisdn;
    private int mb ;
    private int point;
    private int dayId;
    private String date;
}
