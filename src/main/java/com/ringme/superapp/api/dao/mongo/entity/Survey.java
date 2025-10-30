package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "survey")
@Getter
@Setter
public class Survey {
    private  String msisdn;
    private String S_id;
    private String ques_name;
    private String answers;
    private String q_id;
    private String location;
    private String created;
}
