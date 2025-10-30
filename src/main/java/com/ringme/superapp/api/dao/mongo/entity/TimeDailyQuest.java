package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "timeDaily")
public class TimeDailyQuest {
    private int idEvent;
    private String timeStart;
    private String timeEnd;
}
