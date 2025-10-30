package com.ringme.superapp.api.dao.mongo;

import com.ringme.superapp.api.dao.mongo.entity.MucRoomV2;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public class MucRoomCollection {
    private static final Logger logger = LogManager.getLogger(MucRoomCollection.class);
    private static final String LOG_PREFIX = "[MUCROOM COLLECTION] ";

    private static final int PUBLIC_ROOM_CHANNEL_ID = 1;
    private static final String TABLE_NAME = "muc_room_v2";

    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;

    public String getRoomNameById(String roomId) throws Exception {
        Query query = new Query();
        Criteria c = new Criteria("name").is(roomId);
        query.addCriteria(c);
        MucRoomV2 room = mongoDB_Superapp.findOne(query, MucRoomV2.class, TABLE_NAME);
        if (room != null) {
            return room.getSubject();
        } else {
            logger.info(LOG_PREFIX + " getRoomNameById Room " + room + " : " + roomId);
        }

        return null;
    }

    public MucRoomV2 getRoomNameById(String roomId, Integer channelId) {
        try {
            Query query = new Query();
            Criteria c = new Criteria("name").is(roomId).and("channel_id").is(channelId);
            query.addCriteria(c);
            return mongoDB_Superapp.findOne(query, MucRoomV2.class, TABLE_NAME);
        } catch (Exception e) {
            logger.error("getRoomNameById Error: " + e.getMessage(), e);
        }
        return null;
    }

    public List<MucRoomV2> getAllPublicRoom() {
        List<MucRoomV2> lists = null;
        try {
            Query query = new Query();
            Criteria criteria = Criteria.where("channel_id").is(PUBLIC_ROOM_CHANNEL_ID);
            query.addCriteria(criteria).limit(100);
            lists = mongoDB_Superapp.find(query, MucRoomV2.class, TABLE_NAME);
        } catch (Exception e) {
            logger.error("getAllPublicRoom Error ", e);
        }
        return lists;
    }

    public List<MucRoomV2> getSuggestGroups(List<String> groupIds) {
        List<MucRoomV2> lists = null;
        try {
            Query query = new Query();
            Criteria criteria = Criteria.where("channel_id").is(PUBLIC_ROOM_CHANNEL_ID);
            query.addCriteria(criteria).limit(100);
            lists = mongoDB_Superapp.find(query, MucRoomV2.class, TABLE_NAME);
        } catch (Exception e) {
            logger.error("getAllPublicRoom Error ", e);
        }
        return lists;
    }

    public void createMucRoomV2(String roomName, String room) {
        try {
            MucRoomV2 mucRoomV2 = new MucRoomV2();
            mucRoomV2.setName(room);
            mucRoomV2.setHost("muc.reeng");
            mucRoomV2.setAllow_query_users(true);
            mucRoomV2.setMax_users(500);
            mucRoomV2.setLast_active(new Date());
            mucRoomV2.setCreate_date(new Date());
            mucRoomV2.setSubject(roomName);
            mucRoomV2.setChannel_id(0);
            mongoDB_Superapp.insert(mucRoomV2);
        } catch (Exception e) {
            logger.error("createMucRoomV2 Error ", e);
        }
    }

    public MucRoomV2 getRoomById(String roomId) {
        try {
            Query query = new Query();
            Criteria c = new Criteria("name").is(roomId);
            query.addCriteria(c);
            MucRoomV2 room = mongoDB_Superapp.findOne(query, MucRoomV2.class, TABLE_NAME);
            if (room != null) {
                return room;
            } else {
                logger.info(LOG_PREFIX + " getRoomNameById Room " + room + " : " + roomId);
            }
        } catch (Exception e) {
            logger.error("getRoomById|RooomId|" + roomId + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public void updateAvatarGroup(MucRoomV2 mucRoomV2) {
        Query query = new Query(Criteria.where("name").is(mucRoomV2.getName()));
        try {
            Update update = new Update();
            update.set("avatar_created", mucRoomV2.getAvatar_created());
            update.set("avatar_path", mucRoomV2.getAvatar_path());
            mongoDB_Superapp.updateFirst(query,update,MucRoomV2.class,TABLE_NAME);
        } catch (Exception e) {
            logger.error("updateAvatarGroup|Data|" + mucRoomV2 + "|Exception|" + e.getMessage(), e);
        }
    }
}
