package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "answers")
public class Answers {
    private String S_id;
    private String ques_id;
    private String asw_id;
    private String type;
    private String name_asw;
    private String next_q;
}
