package com.ringme.superapp.api.dao.mongo;

import com.ringme.superapp.api.dao.mysql.entity.User;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

@Service
@Log4j2
public class UserNotificationCollection {
    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;

    public int deleteUserNotifications(String msisdn) {
        try {
            // delete userinfo
            log.info("deleteUserInfo|Msisdn|" + msisdn + "|User info|" + deleteUser(msisdn));
            // delete notifications
            Query query = new Query(Criteria.where("msisdn").is(msisdn));
            int total = (int) mongoDB_Superapp.remove(query,"messageInfo").getDeletedCount();
            return total;
        } catch (Exception e) {
            log.error("deleteUserInfo|");
        }
        return 0;
    }

    public int deleteUser(String msisdn) {
        Query query = new Query(Criteria.where("username").is(msisdn));
        try {
            return (int) mongoDB_Superapp.remove(query, User.class, "users").getDeletedCount();
        } catch (Exception e) {
            log.error("deleteUser|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }
}
