package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "file_upload")
public class FileUpload {
    @Id
    private String id;
    private String msisdn;
    private String media_path;
    private String thumb;
    private String group_id;
    private String type;
}
