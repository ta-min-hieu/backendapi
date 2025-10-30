package com.ringme.superapp.api.dao.mongo;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mongo.entity.Vote_User;
import com.ringme.superapp.api.service.RedisService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Repository
@Log4j2
public class VoteCollection {
    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;
    @Autowired
    private RedisService redisService;

    public void saveVote(String msisdn, int event_id, int content_id, int vote_number) {
        try {
            Query query = new Query(Criteria
                    .where("msisdn").is(msisdn)
                    .and("event_id").is(event_id));
            // remove
            long start = System.currentTimeMillis();
            Date date = new Date();
            String dateString = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
            Vote_User voteUser = new Vote_User();
            voteUser.setMsisdn(msisdn);
            voteUser.setEvent_id(event_id);
            voteUser.setContent_id(content_id);
            voteUser.setCreated_at(date);
            if (vote_number == 1) {
//                mongoDB_Superapp.remove(query, Vote_User.class);
                Vote_User voteUser1 = mongoDB_Superapp.findAndRemove(query, Vote_User.class);
                if (voteUser1 != null) {
                    // decrease total
                    String key = "vote:" + event_id + ":" + voteUser1.getContent_id();
                    redisService.getRedisUICluster().opsForHash().increment(key, "total", -1);
                    redisService.getRedisUICluster().opsForHash().put(key, "updated_at", dateString);
                }
                mongoDB_Superapp.save(voteUser);
            } else {
                List<Vote_User> list = mongoDB_Superapp.find(query.with(Sort.by(Sort.Direction.DESC, "created_at")), Vote_User.class);
                if (list.size() < vote_number) {
                    mongoDB_Superapp.save(voteUser);
                } else {
                    query = new Query(Criteria.where("msisdn").is(msisdn)
                            .and("event_id").is(event_id)
                            .and("content_id").is(list.get(vote_number - 1).getContent_id()));
//                    mongoDB_Superapp.remove(query, Vote_User.class);
                    Vote_User voteUser1 = mongoDB_Superapp.findAndRemove(query, Vote_User.class);
                    if (voteUser1 != null) {
                        // decrease total
                        String key = "vote:" + event_id + ":" + voteUser1.getContent_id();
                        redisService.getRedisUICluster().opsForHash().increment(key, "total", -1);
                        redisService.getRedisUICluster().opsForHash().put(key, "updated_at", dateString);
                    }
                    mongoDB_Superapp.save(voteUser);
                }
            }
            // increase total
            String key = "vote:" + event_id + ":" + content_id;
            redisService.getRedisUICluster().opsForHash().increment(key, "total", 1);
            redisService.getRedisUICluster().opsForHash().put(key, "updated_at", dateString);
            long proc = System.currentTimeMillis() - start;
            log.info("saveVote|Msisdn|" + msisdn + "|Event|" + event_id + "|Save|" + proc);
        } catch (Exception e) {
            log.error("saveVote|Msisdn|" + msisdn + "|Event|" + event_id + "|Contents|" + content_id + "|Exception|" + e.getMessage(), e)
            ;
        }
    }

    public List<Vote_User> getListVoteUser(String msisdn, int event_id) {
        try {
            Query query = new Query(Criteria.where("msisdn").is(msisdn).and("event_id").is(event_id));
            List<Vote_User> list = mongoDB_Superapp.find(query, Vote_User.class);
            return list;
        } catch (Exception e) {
            log.error("getListVoteUser|Msisdn|" + msisdn + "|Exception|" +
                    e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public void removeVote(String msisdn, int eventId, int contentId) {
        try {
            Query query = new Query(Criteria.where("msisdn").is(msisdn).and("event_id").is(eventId).and("content_id").is(contentId));
            mongoDB_Superapp.remove(query, Vote_User.class);
            // increase total
            String key = "vote:" + eventId + ":" + contentId;
            Date date = new Date();
            String dateString = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
            redisService.getRedisUICluster().opsForHash().increment(key, "total", -1);
            redisService.getRedisUICluster().opsForHash().put(key, "updated_at", dateString);
        } catch (Exception e) {
            log.error("removeVote|Msisdn|" + msisdn + "|Event|" + eventId + "|Content|" + contentId + "|Exception|" + e.getMessage(), e);
        }
    }

    public JsonObject deleteData(String msisdn, int eventId, int contentId) {
        JsonObject jsonObject = new JsonObject();
        try {
            Query query = new Query();
            Criteria criteria = Criteria.where("event_id").is(eventId);
            if (!msisdn.equals("0")) {
                criteria.and("msisdn").is(msisdn);
            }
            if (contentId > 0) {
                criteria.and("content_id").is(contentId);
            }
            query.addCriteria(criteria);
            List<Vote_User> list = mongoDB_Superapp.findAllAndRemove(query, Vote_User.class);
            jsonObject.add("data", new Gson().toJsonTree(list));
        } catch (Exception e) {
            log.error("deleteData|Msisdn|" + msisdn + "|Event|" + eventId + "|Content|" + contentId + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }

    public boolean saveVoteEdit(String msisdn, int eventId, int contentId, int voteNumber) {
        try {
            Query query = new Query(Criteria.where("event_id").is(eventId).and("msisdn").is(msisdn));
            List<Vote_User> list = mongoDB_Superapp.find(query, Vote_User.class, "vote_user");
            if (list.size() == voteNumber) {
                return false;
            } else {
                for (Vote_User v : list) {
                    if (v.getContent_id() == contentId) {
                        return false;
                    }
                }
                Vote_User voteUser = new Vote_User();
                Date date = new Date();
                String dateString = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
                voteUser.setMsisdn(msisdn);
                voteUser.setEvent_id(eventId);
                voteUser.setContent_id(contentId);
                voteUser.setCreated_at(date);
                mongoDB_Superapp.save(voteUser);
                // increase total
                String key = "vote:" + eventId + ":" + contentId;
                redisService.getRedisUICluster().opsForHash().increment(key, "total", 1);
                redisService.getRedisUICluster().opsForHash().put(key, "updated_at", dateString);
                return true;
            }

        } catch (Exception e) {
            log.error("saveVoteEdit|Event|" + eventId + "|Msisdn|" + msisdn + "|Content|" + contentId + "|Exception|" + e.getMessage(), e);
        }
        return false;
    }
}
