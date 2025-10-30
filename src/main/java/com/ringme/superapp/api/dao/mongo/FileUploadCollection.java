package com.ringme.superapp.api.dao.mongo;

import com.ringme.superapp.api.dao.mongo.entity.FileUpload;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Repository;


@Repository
@Log4j2
public class FileUploadCollection {
    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;

    public void saveFileUpload(FileUpload file) {
        try {

            mongoDB_Superapp.save(file);
        } catch (Exception e) {
            log.error("saveFileUpload|Data|" + file + "|Exception|" + e.getMessage(), e);
        }
    }
}
