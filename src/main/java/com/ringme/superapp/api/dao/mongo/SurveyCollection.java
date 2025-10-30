package com.ringme.superapp.api.dao.mongo;

import com.ringme.superapp.api.dao.mongo.entity.Answers;
import com.ringme.superapp.api.dao.mongo.entity.Questions;
import com.ringme.superapp.api.dao.mongo.entity.Survey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@Repository
public class SurveyCollection {
    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;

    public List<Answers> findAnswers(String S_id){
        Query query = new Query(Criteria.where("S_id").is(S_id).and("ques_id").is("1"));
        return mongoDB_Superapp.find(query,Answers.class,"answers");
    }

    public Questions findQuestion(String S_id){
        Query query= new Query(Criteria.where("S_id").is(S_id).and("ques_id").is("1"));
        return mongoDB_Superapp.findOne(query,Questions.class,"questions");
    }

    public Answers findAnswersById(String S_id,String aws_id){
        Query query =new Query(Criteria.where("S_id").is(S_id).and("asw_id").is(aws_id));
        return mongoDB_Superapp.findOne(query,Answers.class,"answers");
    }

    public Questions findQuestionByNextId(String S_id,String next_id){
        Query query = new Query(Criteria.where("S_id").is(S_id).and("ques_id").is(next_id));
        return mongoDB_Superapp.findOne(query,Questions.class,"questions");
    }

    public List<Answers> findAnswersByQuesId(String S_id,String ques_id){
        Query query = new Query(Criteria.where("S_id").is(S_id).and("ques_id").is(ques_id));
        return mongoDB_Superapp.find(query,Answers.class,"answers");
    }

    public void saveReview(Survey review){
        mongoDB_Superapp.insert(review);
    }

    public boolean checkSurvey(String msisdn,String S_id){
        List<Survey> list;
        Date date = new Date();
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy/MM/dd");
        String strDate = formatter.format(date);
        Query query = new Query(Criteria.where("msisdn").is(msisdn).and("created").is(strDate).and("S_id").is(S_id));
        list =mongoDB_Superapp.find(query,Survey.class,"survey");
        return list.size()>0;
    }

    public boolean checkContinue(String msisdn,String S_id,String q_id){
        List<Survey> list;
        Date date = new Date();
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy/MM/dd");
        String strDate = formatter.format(date);
        Query query = new Query(Criteria.where("msisdn").is(msisdn).and("created").is(strDate).and("S_id").is(S_id).and("q_id").is(q_id));
        list =mongoDB_Superapp.find(query,Survey.class,"survey");
        return list.size()>0;
    }
    public List<Survey> findAllSurvey(String datetime){
        Query query = new Query(Criteria.where("created").is(datetime).and("q_id").is("1").and("S_id").is("1"));
        return mongoDB_Superapp.find(query,Survey.class,"survey");
    }
    public Survey findOneSurveyByIdAsw(String msisdn,String datetime){
        Query query = new Query(Criteria.where("created").is(datetime).and("msisdn").is(msisdn).and("answers").is("Please share location"));
        return mongoDB_Superapp.findOne(query,Survey.class,"survey");
    }

}
