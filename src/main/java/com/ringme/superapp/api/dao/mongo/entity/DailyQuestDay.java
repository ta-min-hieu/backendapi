package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Setter
@Getter
@Document(collection = "dailyquest_day")
public class DailyQuestDay {
    private String msisdn;
    private List<Day> days;
}
