package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Document(collection = "viewStories")
@Getter
@Setter
public class ViewStories {
    private String fileId;
    private String userId;
    private Date timeView;

}
