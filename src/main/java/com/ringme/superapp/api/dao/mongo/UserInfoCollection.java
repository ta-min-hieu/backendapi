package com.ringme.superapp.api.dao.mongo;

import com.google.gson.Gson;
import com.ringme.superapp.api.dao.mongo.entity.ProfileMessage;
import com.ringme.superapp.api.dao.mongo.entity.SuperappCover;
import com.ringme.superapp.api.dao.mongo.entity.UsersAvatar;
import com.ringme.superapp.api.dao.mysql.entity.Message;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.utils.RabbitMqUtils;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class UserInfoCollection {
    private static final Logger logger = LogManager.getLogger(UserInfoCollection.class);

    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;
    @Autowired
    private RabbitMqUtils rabbitmq;

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'profiles:' + #username")
    public List<Message> getProfileResource(String username) {
        List<Message> ls = new ArrayList<Message>();
        try {
            // select cover
            Query query = new Query();
            Criteria criteria = Criteria.where("uname").is(username);
            query.addCriteria(criteria);
            query.with(Sort.by(Direction.DESC, "created"));
            SuperappCover mCover = mongoDB_Superapp.findOne(query, SuperappCover.class, "superapp_cover");

            if (mCover != null) {
                Message m = new Message();
                m.setMessage_id(1);
                m.setMessage_sid(mCover.getId());
                m.setUrlpath(mCover.getPath());
                m.setType(1);
                m.setCachepath("");
                m.setZone(mCover.getMediasrv());
                ls.add(m);
            }

            // select album khong order


            List<ProfileMessage> lAlbum = mongoDB_Superapp.find(query, ProfileMessage.class, "superapp_profile");
            Message m;
            for (ProfileMessage pm : lAlbum) {
                m = new Message();
                m.setMessage_id(510);
                m.setMessage_sid(pm.getSid());
                m.setUrlpath(pm.getPath());
                m.setType(2);
                m.setCachepath(pm.getThumb());
                m.setZone(pm.getMediasrv());
                ls.add(m);
            }

        } catch (Exception e) {
            logger.error("getProfileResource msisdn=" + username, e);
        }
        return ls;
    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'lavt:' + #ua.uname")
    public void saveUsersAvatar(UsersAvatar ua) {
        mongoDB_Superapp.save(ua, "users_avatar");
    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'lavt:' + #uname")
    public void removeUsersAvatar(String uname, Long lavatar) {
        try {
            // select album
            Query query = new Query();
            Criteria criteria = Criteria.where("uname").is(uname).and("lavatar").is(lavatar);
            query.addCriteria(criteria);
            mongoDB_Superapp.remove(query, "users_avatar");
        } catch (Exception e) {
            logger.error("getListUsersAvatar msisdn=" + uname, e);
        }
    }
    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'lavt:' + #uname")
    public UsersAvatar getLastAvatarByUname(String uname) {
        List<UsersAvatar> lists = new ArrayList<UsersAvatar>();
        try {
            Query query = new Query();
            Criteria criteria = Criteria.where("uname").in(uname);
            query.with(Sort.by(Direction.DESC, "lavatar")).limit(1);
            query.addCriteria(criteria);
            lists = mongoDB_Superapp.find(query, UsersAvatar.class, "users_avatar");
            if (!CollectionUtils.isEmpty(lists)) {
                return lists.get(0);
            }
        } catch (Exception e) {
            logger.error("getRoomListRoomInfo Error ", e);
        }
        return null;
    }

    public List<UsersAvatar> getListUsersAvatar(String username) {
        List<UsersAvatar> ls = new ArrayList<UsersAvatar>();
        try {
            // select album
            Query query = new Query();
            Criteria criteria = Criteria.where("uname").is(username);
            query.addCriteria(criteria);
            ls = mongoDB_Superapp.find(query, UsersAvatar.class, "users_avatar");
        } catch (Exception e) {
            logger.error("getListUsersAvatar msisdn=" + username, e);
        }
        return ls;
    }

    public User getUserinfo(String username) {
        User object = null;
        try {
            Query query = new Query(Criteria.where("username").is(username));
            object = (User) mongoDB_Superapp.findOne(query, User.class, "users");
        } catch (Exception e) {
            logger.error("getUserinfo", e);
        }
        return object;
    }

    /*
     * @see username, lavatar, name, status, active, gender, birthday,
     * permission, lastseen
     */
    public List<User> getListUserinfo(List<String> lUser) {
        List<User> lUInfo = null;
        try {
            Query query = new Query(Criteria.where("username").in(lUser));
            query.fields().include("username");
            query.fields().include("lavatar");
            query.fields().include("last_avatar");
            query.fields().include("name");

            query.fields().include("status");
            query.fields().include("active");
            query.fields().include("gender");
            query.fields().include("birthday");
            query.fields().include("permission");
            query.fields().include("lastseen");

            query.fields().include("currOperator");
            query.fields().include("desktop");
            query.fields().include("e2e_prekey");

            lUInfo = mongoDB_Superapp.find(query, User.class, "users");

        } catch (Exception e) {
            logger.error("getUserinfo", e);
        }
        return lUInfo;
    }



//    public User getUserinfoV3(String username) {
//        User object = null;
//        try {
//            String newUser = ReengUtils.convertNumber(username);
//
//            if (username.equals(newUser)) {
//                Query query = new Query(Criteria.where("username").is(username));
//                object = (User) mongoDB_Superapp.findOne(query, User.class, "users");
//            } else {
//                List<String> luser = new ArrayList<>();
//                luser.add(username);
//                luser.add(newUser);
//                Query query = new Query(Criteria.where("username").in(luser));
//                object = (User) mongoDB_Superapp.findOne(query, User.class, "users");
//            }
//        } catch (Exception e) {
//            logger.error("getUserinfo", e);
//        }
//        return object;
//    }

    public void deleteProfileImage(String sid) throws Exception {

        Query q = Query.query(Criteria.where("sid").is(sid));
        ProfileMessage p = mongoDB_Superapp.findOne(q, ProfileMessage.class, "mocha_profile");

        if (p != null) {
            mongoDB_Superapp.remove(Query.query(Criteria.where("_id").is(new ObjectId(p.getId()))), "mocha_profile");
            // push to queue remove_profile
            boolean ret = deleteImage(p);
            if (!ret)
                mongoDB_Superapp.insert(p, "mocha_profile_delete");
        }
    }

    private boolean deleteImage(ProfileMessage p) {
        try {
            Map<String, Object> map = new HashMap<String, Object>();
            map.put("rowkey", p.getSid());
            map.put("action", "REMOVE_PROFILE");
            map.put("username", p.getUname());
            map.put("type", 2); // profile
            map.put("path", p.getPath());
            map.put("mediasrv", p.getMediasrv());

            String msg = ReengUtils.toJson(map);
            String queue = "";
            if ("hlkakoak76".equals(p.getMediasrv())) {
                queue = "user_profile_hlkakoak_76";
            } else if ("hlkakoak77".equals(p.getMediasrv())) {
                queue = "user_profile_hlkakoak_77";
            } else if ("hlkakoak84".equals(p.getMediasrv())) {
                queue = "user_profile_hlkakoak_84";
            } else if ("hlkakoak87".equals(p.getMediasrv())) {
                queue = "user_profile_hlkakoak_87";
            } else if ("hlkakoak92".equals(p.getMediasrv())) {
                queue = "user_profile_hlkakoak_92";
            } else {
                return false;
            }

            logger.info("REMOVE_IMAGE_SEND QUEUE " + queue + " msisdn=" + p.getUname() + "|messageId=" + p.getSid());
            if (StringUtils.isNotEmpty(queue)) {
                rabbitmq.sendMessage2Queue139(queue, msg);
            }

            return true;
        } catch (Exception e) {
            logger.info("[Exception ]", e);
            return false;
        }

    }

    public void save(User user) {
        try {
            logger.info("INSERT MONGODB: " + user.getUsername());
            User user1 = mongoDB_Superapp.insert(user, "users");
            logger.info("INSERT MONGODB: " + user.getUsername() + "|" + new Gson().toJson(user1));
        } catch (Exception e) {
            logger.error("save|User|" + new Gson().toJson(user) + "|Exception|" + e.getMessage(), e);
        }
    }

    public void update(User user) {
        try {
            logger.info("UPDATE MONGODB: " + user.getUsername());
            Query query = new Query(Criteria.where("username").is(user.getUsername()));
            User updatedUser = mongoDB_Superapp.findAndReplace(query, user, "users");
            logger.info("UPDATE MONGODB: " + user.getUsername() + "|" + new Gson().toJson(updatedUser));
        } catch (Exception e) {
            logger.error("update|User|" + new Gson().toJson(user) + "|Exception|" + e.getMessage(), e);
        }
    }

    /**
     * @param username
     * @param code
     * @param codeExp
     */
    public void updateOtpOfUser(String username, String code, Date codeExp, boolean relogin) {
        try {

            logger.info("UPDATE MONGODB: " + username);
            Query query = Query.query(Criteria.where("username").is(username));
            Update update = Update.update("password", code).set("password_expired", codeExp).currentDate("last_login");

            if (relogin) {
                update = update.currentDate("created_at");
            }
            mongoDB_Superapp.updateFirst(query, update, "users");
        } catch (Exception e) {
            logger.error("updateOtpOfUser|Username|" + username + "|Code|" + code + "|Exception|" + e.getMessage(), e);
        }
    }

    public void updatePasswordWebOfUser(String username, String passwordWeb) {
        try {
            logger.info("UPDATE MONGODB: " + username);
            Query query = Query.query(Criteria.where("username").is(username));
            Update update = Update.update("password_web", passwordWeb);

            update = update.currentDate("created_at");

            mongoDB_Superapp.updateFirst(query, update, "users");
        } catch (Exception e) {
            logger.error("Username: {}, passwordWeb: {}, exeption: {}", username, passwordWeb, e.getMessage(), e);
        }
    }

    public void updateBirthdayReminder(String username, int birthdayReminder) {
        Query query = Query.query(Criteria.where("username").is(username));
        Update update = new Update();
        update.set("birthday_reminder", birthdayReminder);
        mongoDB_Superapp.updateFirst(query, update, "users");
    }

    public void setBlockUser(String msisdn, int isBlock) {
        Query query = Query.query(Criteria.where("username").is(msisdn));
        Update update = new Update();
        update.set("token", "BLOCKSYS");
        update.set("password", "BLOCKSYS");
        if (isBlock == 1) {
            update.set("blocked_date", new Date());
        } else {
            update.set("unblocked_date", new Date());
        }
        mongoDB_Superapp.updateFirst(query, update, "users");

    }
    public void updateBirthday(String username, Date birthday) {
        Query query = Query.query(Criteria.where("username").is(username));
        Update update = new Update();

        update.set("birthday", birthday);
        mongoDB_Superapp.updateFirst(query, update, "users");
    }
}
