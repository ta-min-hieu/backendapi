package com.ringme.superapp.api.dao.mongo.entity;


import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "dailyquest")
public class Day {
    private int dayId;
    private int mb;
    private int point;
    private boolean check;
}
