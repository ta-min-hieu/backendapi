package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
@Getter
@Setter
@Document(collection = "storyfile")
public class StoryFile {
    @Id
    private String _id;
    private String content;
    private String msisdn;
    private String type;
    private String file_path;
    private Date create_at;
    private int viewNumber;
    private Long duration;
    private String thumbnail;


}
