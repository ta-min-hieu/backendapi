package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "claim")
public class ClaimDailyquest {
    private String msisdn;
    private String date;
    private int mb;
    private int point;
}
