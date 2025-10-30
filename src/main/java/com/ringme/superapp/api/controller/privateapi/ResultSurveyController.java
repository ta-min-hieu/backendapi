package com.ringme.superapp.api.controller.privateapi;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mongo.SurveyCollection;
import com.ringme.superapp.api.dao.mongo.entity.Survey;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequestMapping("privateapi/survey")
@RestController
public class ResultSurveyController {
    private static final Logger logger = LogManager.getLogger(ResultSurveyController.class);

    @Autowired
    private SurveyCollection surveyCollection;


    @RequestMapping(value = "/result", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public ResponseEntity<?> getAllResultSurvey(@RequestParam ("datetime") String datetime){
        try {
            List<Survey> surveys = surveyCollection.findAllSurvey(datetime);
            List<Map<String ,Object>> list = new ArrayList<>();
            surveys.forEach(t ->{
                Map<String,Object> m = new HashMap<>();
                Survey su =surveyCollection.findOneSurveyByIdAsw(t.getMsisdn(),datetime);
                String[] s = su.getLocation().split("\\-");
                m.put("msisdn",t.getMsisdn());
                m.put("answer",t.getAnswers());
                m.put("location",s);
                list.add(m);
            });
            Map<String,Object> map = new HashMap<>();
            map.put("errorCode", 0);
            map.put("desc", "Success");
            map.put("result",list);
            logger.info("[SurveyAnser_LIST]|" +  "|" + new Gson().toJson(list));
            return ResponseEntity.status(HttpStatus.OK).body(map);

        }catch (Exception e){
            logger.error("FailException", e.getMessage(), e);
            JsonObject obj = new JsonObject();
            obj.addProperty("errorCode", -1);
            obj.addProperty("desc", "Fail");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(obj.toString());
        }
    }
}
