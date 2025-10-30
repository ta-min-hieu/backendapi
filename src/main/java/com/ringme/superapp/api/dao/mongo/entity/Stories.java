package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Document(collection = "stories")
@Getter
@Setter
@ToString
public class Stories {
    @Id
    private String _id;
    private String storyUser;
    private String storyOwner;
    private List<StoryFile> details;
    private long createdTime;
    private String domainFile;

    public Stories(Stories story) {
        this.storyOwner = story.getStoryUser();
        this.storyUser = story.getStoryUser();
        this.details = story.getDetails();
        this.createdTime = story.getCreatedTime();
    }

    public Stories() {

    }

}
