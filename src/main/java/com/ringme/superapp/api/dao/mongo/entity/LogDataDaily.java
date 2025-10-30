package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "logdata")
@Getter
@Setter
public class LogDataDaily {
    private String msisdn;
    private int mb;
    private int point;
    private String date;
}
