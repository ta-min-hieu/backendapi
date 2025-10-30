package com.ringme.superapp.api.dao.mongo;

import com.mongodb.client.result.UpdateResult;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.entity.BackupMessage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Repository
public class BackupMessageCollection {
    private static final Logger logger = LogManager.getLogger(BackupMessageCollection.class);

    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private RestTemplate restTemplate;

    public void saveBackupMessage(BackupMessage bc) {
        Query query = new Query();
        Criteria criteria = Criteria.where("username").is(bc.getUsername());
        query.addCriteria(criteria);
        Update update = new Update();
        update.set("capacity", bc.getCapacity());
        update.set("status", 1);
        update.set("mediasrv", bc.getMediasrv());
        update.set("path", bc.getPath());
        update.set("create_date", bc.getCreate_date());
        mongoDB_Superapp.upsert(query, update, "backup_message");
    }

    public List<BackupMessage> getListBackupMessage(String username) {
        List<BackupMessage> ls = new ArrayList<BackupMessage>();
        try {
            Query query = new Query();
            Criteria criteria = Criteria.where("username").is(username).and("status").is(1);
            query.addCriteria(criteria);
//            query.with(Sort.by(Sort.Direction.DESC, "create_date"));
            query.with(Sort.by(Direction.DESC, "create_date"));
            ls = mongoDB_Superapp.find(query, BackupMessage.class, "backup_message");
        } catch (Exception e) {
            logger.error("getListBackupMessage msisdn=" + username, e);
        }
        return ls;
    }

    public void deleteFileBackupMessage(String id) {
        List<BackupMessage> ls = new ArrayList<BackupMessage>();
        try {
            Query query = new Query();
            Criteria criteria = Criteria.where("_id").is(id);
            query.addCriteria(criteria);
            Update update = new Update();
            update.set("status", 0);
            UpdateResult wr = mongoDB_Superapp.updateFirst(query, update, "backup_message");
            if (wr != null) {
                logger.info("DeleteFileBackupMessage " + wr.toString() + "|query=" + query.toString());
            }
        } catch (Exception e) {
            logger.error("getListBackupMessage msisdn=" + id, e);
        }

    }

//    public List<BackupMessage> test(int page) {
//        List<BackupMessage> ls = new ArrayList<BackupMessage>();
//
//        Pageable pageable = new PageRequest(page, 1000, new Sort());
//        Query query = new Query();
//        query.with(pageable);
//        ls = mongoDB_Superapp.find(query, BackupMessage.class, "backup_message");
//
//        logger.info("====> SIZE = " + ls.size());
//        return ls;
//    }

    public void updateInfo(BackupMessage m) {
        logger.info("====> UPDATE: " + m.getId());
        Query query = new Query();
        Criteria criteria = Criteria.where("_id").is(m.getId());
        query.addCriteria(criteria);
        Update update = new Update();
        update.set("mediasrv", "timor158");

        mongoDB_Superapp.updateFirst(query, update, "backup_message");
    }

    public List<BackupMessage> getListBackupMessageV2(String username) {
        List<BackupMessage> ls = new ArrayList<BackupMessage>();
        try {
            Query query = new Query();
            Criteria criteria = Criteria.where("username").is(username);
            query.addCriteria(criteria);
            query.with(Sort.by(Direction.DESC, "create_date"));
            ls = mongoDB_Superapp.find(query, BackupMessage.class, "backup_message");
        } catch (Exception e) {
            logger.error("getListBackupMessage msisdn=" + username, e);
        }
        return ls;
    }

    public void deleteFileBackupMessageV2(String msisdn) {
        try {
            List<BackupMessage> list = getListBackupMessageV2(msisdn);
            for (BackupMessage b : list) {
                String path = b.getPath();
                String server = path.split("\\/")[0];
                path = path.replace(server, "");
                path = appConfig.getRemove_file_message_source() + path;
                server = server.replace("timor", "");
                deleteFile(server, path);
                logger.info("deleteFileBackupMessageV2|" + server + "|path|" + path);
            }
        } catch (Exception e) {
            logger.error("deleteFileBackupMessageV2|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
    }

    private void deleteFile(String server, String path) {
        String url = appConfig.getApi_remove_file_message();
        try {
            url = url.replace("_SERVER_", server);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.add("Accept-language", "1");
            MultiValueMap<String, Object> map = new LinkedMultiValueMap<String, Object>();
            map.add("file_path", path);
            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<MultiValueMap<String, Object>>(map, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            String response_string = response.getBody();
            logger.info("deleteVideos|" + server + "|Path|" + path + "|Response|" + response_string);
        } catch (Exception e) {
            logger.error("deleteVideos|" + server + "|Path|" + path + "|Exception|" + e.getMessage(), e);
        }
    }
}
