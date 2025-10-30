package com.ringme.superapp.api.dao.mongo;

import com.mongodb.client.result.DeleteResult;
import com.ringme.superapp.api.dao.mongo.entity.*;
import com.ringme.superapp.api.exception.RecordNotFoundException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public class DailyQuestCollection {

    private static final Logger logger = LogManager.getLogger(DailyQuestCollection.class);

    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;
    public List<Day> findAllDay() {
        return mongoDB_Superapp.findAll(Day.class, "dailyquest");
    }
    public Day findOneDay(int dayId){
        Day day = new Day();
        try {
            Query query = new Query(Criteria.where("dayId").is(dayId));
            day= mongoDB_Superapp.findOne(query,Day.class,"dailyquest");
        }catch (Exception e){
            logger.error("[findOneDay]:"+e.getMessage(),e);
        }
        return day;
    }

    public DailyQuestUser findUserByMsisdnAndDay(String msisdn, String date){
        DailyQuestUser dailyQuest = new DailyQuestUser();
        try {
            Query query = new Query(Criteria.where("msisdn").is(msisdn).and("date").is(date));
            dailyQuest=mongoDB_Superapp.findOne(query, DailyQuestUser.class,"dailyquest_user");
        }catch (Exception e){
            logger.error("[findUserByMsisdnAndDay]:"+e.getMessage(),e);
        }
        return dailyQuest;
    }

    public void insertDailyQuest(DailyQuestUser dailyQuest) {
        mongoDB_Superapp.insert(dailyQuest, "dailyquest_user");
    }

    public void insertDailyQuestDay(DailyQuestDay dailyQuestDay) {
        mongoDB_Superapp.insert(dailyQuestDay, "dailyquest_day");
    }
    public void insertLogData(LogDataDaily logDataDaily) {
        mongoDB_Superapp.insert(logDataDaily, "logdata");
    }
    public DailyQuestDay findDailyQuestDayByMsisdn(String msisdn){
        DailyQuestDay dailyQuestDay = new DailyQuestDay();
            Query query = new Query(Criteria.where("msisdn").is(msisdn));
            dailyQuestDay= mongoDB_Superapp.findOne(query,DailyQuestDay.class,"dailyquest_day");
        return dailyQuestDay;
    }
    public void updateDailyQuestDay(String msisdn, int dayId) {
        try {
            Query query = new Query(Criteria.where("msisdn").is(msisdn));
            DailyQuestDay d = mongoDB_Superapp.findOne(query, DailyQuestDay.class, "dailyquest_day");
            List<Day> days =d.getDays();
            for (Day ds : days) {
                if (ds.getDayId() == dayId)
                    ds.setCheck(true);
            }
            Update update = (new Update()).set("days", days);
            mongoDB_Superapp.updateFirst(query, update, "dailyquest_day");
        } catch (Exception e) {
            logger.error("[updateDailyQuestDay]:" + e.getMessage(), e);
        }
    }
    public void removeDailyQuestDay(String msisdn) throws RecordNotFoundException{
        Query query = new Query(Criteria.where("msisdn").is(msisdn));
        DeleteResult dr = mongoDB_Superapp.remove(query,"dailyquest_day");
        if(dr.getDeletedCount() == 0) throw new RecordNotFoundException("msisdn: not exist !!!");
    }
    public DailyQuestUser findUserByDayId(int dayId , String msisdn){
       Query query = new Query(Criteria.where("dayId").is(dayId).and("msisdn").is(msisdn));
       return mongoDB_Superapp.findOne(query,DailyQuestUser.class,"dailyquest_user");
    }

    public void insertBuyPack(BuyPack buyPack) {
        mongoDB_Superapp.insert(buyPack, "buypack");
    }
    public ButtonMission findButton(int id){
        ButtonMission buttonMission = new ButtonMission();
        try {
            Query query = new Query(Criteria.where("id").is(id));
            buttonMission= mongoDB_Superapp.findOne(query,ButtonMission.class,"button_mission");
        }catch (Exception e){
            logger.error("[findButton]:"+e.getMessage(),e);
        }
        return buttonMission;
    }
    public BuyPack findByPackByMsisdn(String msisdn){
        Query query = new Query(Criteria.where("msisdn").is(msisdn));
        return mongoDB_Superapp.findOne(query,BuyPack.class,"buypack");
    }
    public void removeUser(String msisdn) {
        Query query = new Query(Criteria.where("msisdn").is(msisdn));
        mongoDB_Superapp.remove(query,"dailyquest_user");
    }

    public List<DailyquestImage> findImage(String[] names){
        Query query = new Query(Criteria.where("name").in(names));
        List<DailyquestImage> dailyquestImages = mongoDB_Superapp.find(query,DailyquestImage.class,"dailyquest_image");
        return  dailyquestImages;
    }
    public List<DailyquestText> findText(String[] ids){
        Query query = new Query(Criteria.where("id").in(ids));
        List<DailyquestText> dailyquestTexts =mongoDB_Superapp.find(query,DailyquestText.class,"dailyquest_text");
        return dailyquestTexts;
    }
    public void inserClaim(ClaimDailyquest claimDailyquest) {
        mongoDB_Superapp.insert(claimDailyquest, "claim");
    }
    public ClaimDailyquest findClaimUser(String msisdn){
        Query query= new Query(Criteria.where("msisdn").is(msisdn));
        ClaimDailyquest claimDailyquest = mongoDB_Superapp.findOne(query,ClaimDailyquest.class,"claim");
        return claimDailyquest;
    }
    public TimeDailyQuest findTimeEvent(int idEvent){
        Query query = new Query(Criteria.where("idEvent").is(idEvent));
        TimeDailyQuest timeDaily = mongoDB_Superapp.findOne(query,TimeDailyQuest.class,"timeDaily");
        return timeDaily;
    }

}
