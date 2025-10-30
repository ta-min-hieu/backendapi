package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Date;

@Document(collection = "vote_user")
@Data
public class Vote_User {
    @Id
    private String id;
    @Field
    private int event_id;
    @Field
    private int content_id;
    @Field
    private String msisdn;
    @Field
    private Date created_at;
}
