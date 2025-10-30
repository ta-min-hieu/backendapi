package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mongo.DailyQuestCollection;
import com.ringme.superapp.api.dao.mongo.entity.*;
import com.ringme.superapp.api.dao.mysql.GameDao;
import com.ringme.superapp.api.exception.RecordNotFoundException;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RedisService;

import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletRequest;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.*;

@RestController
@RequestMapping({"/dailyquest"})
public class DailyQuestController {
    private static final Logger logger = LogManager.getLogger(DailyQuestController.class);

    @Autowired
    private AuthenticationService authService;

    @Autowired
    private DailyQuestCollection dailyQuestCollection;
    @Autowired
    private RedisService redisService;
    @Autowired
    private GameDao gameDao;

    @RequestMapping(value = {"/dialog"}, method = {RequestMethod.POST}, produces = {"application/json;charset=utf-8"})
    public ResponseEntity<?> Dialog(@RequestParam("msisdn") String msisdn,
                                    @RequestParam("timestamp") long timestamp,
                                    @RequestParam(required = false, value = "security") String security,
                                    HttpServletRequest request) {

            logger.info("[Dialog]:msisdn=" + msisdn + "|timestamp=" + timestamp);

            Map<String, Object> map = new HashMap<>();
            String[] nameImages = {"btn_close", "bg_dialog_main", "btn_daily", "btn_grand", "bg_logo"};
            List<DailyquestImage> images = dailyQuestCollection.findImage(nameImages);
            map.put("images", images);
            String[] ids = {"1", "2"};
            List<DailyquestText> texts = dailyQuestCollection.findText(ids);
            map.put("text", texts);
            map.put("errorCode", 0);
            map.put("desc", "Success");
            map.put("domain", "http://cms.kakoak.tls.tl");
            return ResponseEntity.ok().body(map);

    }

    @RequestMapping(value = {"/home"}, method = {RequestMethod.POST}, produces = {"application/json;charset=utf-8"})
    public ResponseEntity<?> goHome(@RequestParam("msisdn") String msisdn,
                                    @RequestParam("timestamp") long timestamp,
                                    @RequestParam(required = false, value = "security") String security,
                                    HttpServletRequest request
    ) throws RecordNotFoundException {
            logger.info("[goHome]:msisdn=" + msisdn + "|timestamp=" + timestamp);

            long yes = timestamp - 86400000;
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy/MM/dd");
            Date d = new Date(timestamp);
            String now = formatter.format(d);
            Date d1 = new Date(yes);
            String yesterday = formatter.format(d1);
            long a = System.currentTimeMillis();
            long count = CountTime(a);


            Map<String, Object> map = new HashMap<>();
            map.put("errorCode", 0);
            map.put("desc", "Success");
            map.put("domain", "http://cmskakoak.ringme.vn:8080/");
            String[] ids = {"4", "9", "10"};
            String[] nameImages = {"bg_btn_check", "bg_btn_checked", "bg_btn_claim"};
            List<DailyquestImage> images = dailyQuestCollection.findImage(nameImages);
            map.put("images", images);
            List<DailyquestText> text = dailyQuestCollection.findText(ids);
            map.put("text", text);
            List<Day> days = dailyQuestCollection.findAllDay();
            DailyQuestUser dailyQuestUser = dailyQuestCollection.findUserByMsisdnAndDay(msisdn, yesterday);
            DailyQuestUser dailyQuestUser1 = dailyQuestCollection.findUserByMsisdnAndDay(msisdn, now);
            DailyQuestDay dailyQuestDays = dailyQuestCollection.findDailyQuestDayByMsisdn(msisdn);
            if (dailyQuestDays == null) {
                map.put("data", days);
                map.put("currentday", 1);
            } else {

                int dem = 0;
                for (Day day : dailyQuestDays.getDays()) {
                    if (day.isCheck() == true) {
                        dem++;
                    }
                }
                if (dem == days.size()) {
                    map.put("data", dailyQuestDays.getDays());
                    map.put("currentday", dem + 1);
                    map.put("countdownTime", 0);
                } else {
                    if (dailyQuestUser == null) {
                        if (dailyQuestUser1 == null) {
                            dailyQuestCollection.removeDailyQuestDay(msisdn);
                            dailyQuestCollection.removeUser(msisdn);
                            map.put("data", days);
                        } else {
                            map.put("data", dailyQuestDays.getDays());
                        }
                        map.put("countdownTime", count);
                        map.put("currentday", 1);
                    } else {

                        DailyQuestUser user = dailyQuestCollection.findUserByDayId(dem, msisdn);
                        logger.info("TimeUser:" + user.getDate());
                        if (user.getDate().equals(now)) {
                            map.put("currentday", dem);
                        } else {
                            map.put("currentday", dem + 1);
                        }
                        map.put("data", dailyQuestDays.getDays());
                        map.put("countdownTime", count);
                    }
                }

            }
            logger.info("Data:" + new Gson().toJson(map));
            return ResponseEntity.ok().body(map);

    }

    @RequestMapping(value = {"day"}, method = {RequestMethod.POST}, produces = {"application/json;charset=utf-8"})
    public ResponseEntity<?> Checkin(@RequestParam("msisdn") String msisdn,
                                     @RequestParam("dayId") int dayId,
                                     @RequestParam("timestamp") long timestamp,
                                     @RequestParam(required = false, value = "security") String security,
                                     HttpServletRequest request
    ) throws ReengNotAuthorizedException {

            logger.info("[Checkin]:msisdn=" + msisdn + "|date=" + timestamp);
            if (StringUtils.isNotEmpty(security)) {
                authService.checkAuthorizationV2("dailyquest", request, timestamp, security, msisdn, dayId);
            }
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy/MM/dd");
            Date d = new Date(timestamp);
            String now = formatter.format(d);
            String[] nameImages = {"bg_dialog_result", "btn_close", "bg_logo", "btn_checked_result", "btn_result"};
            List<DailyquestImage> images = dailyQuestCollection.findImage(nameImages);
            String[] ids = {"5", "6"};
            List<DailyquestText> text = dailyQuestCollection.findText(ids);
            if (dayId == 1) {
                List<Day> days = dailyQuestCollection.findAllDay();
                DailyQuestDay dailyQuestDay = new DailyQuestDay();
                dailyQuestDay.setMsisdn(msisdn);
                dailyQuestDay.setDays(days);
                dailyQuestCollection.insertDailyQuestDay(dailyQuestDay);
            }
            Day day = dailyQuestCollection.findOneDay(dayId);
            DailyQuestUser dailyQuest = new DailyQuestUser();
            dailyQuest.setMsisdn(msisdn);
            dailyQuest.setDayId(dayId);
            dailyQuest.setMb(day.getMb());
            dailyQuest.setPoint(day.getPoint());
            dailyQuest.setDate(now);
            dailyQuestCollection.insertDailyQuest(dailyQuest);
            dailyQuestCollection.updateDailyQuestDay(msisdn, dayId);
            long a = System.currentTimeMillis();
            long count = CountTime(a);
            AddPointUser(msisdn, String.valueOf(day.getPoint()));
            AddDataUser(msisdn, String.valueOf(day.getMb()));
            Map<String, Object> m = new HashMap<>();
            m.put("text", text);
            m.put("images", images);
            m.put("domain", "http://cmskakoak.ringme.vn:8080/");
            m.put("errorCode", 0);
            m.put("desc", "Success");
            m.put("countdownTime", count);
            m.put("point", day.getPoint());
            m.put("mb", day.getMb());

            // log data
            LogDataDaily logdata = new LogDataDaily();
            logdata.setMsisdn(msisdn);
            logdata.setMb(day.getMb());
            logdata.setPoint(day.getPoint());
            logdata.setDate(now);
            dailyQuestCollection.insertLogData(logdata);
            return ResponseEntity.ok().body(m);


    }

    @RequestMapping(value = {"grandQuest"}, method = {RequestMethod.POST}, produces = {"application/json;charset=utf-8"})
    public ResponseEntity<?> GrandQuest(@RequestParam("msisdn") String msisdn,
                                        @RequestParam("timestamp") long timestamp,
                                        @RequestParam(required = false, value = "security") String security,
                                        HttpServletRequest request
    ) throws ReengNotAuthorizedException {
            Long start = System.currentTimeMillis();
            logger.info("[GrandQuest:]msisdn=" + msisdn + "|timestamp=" + timestamp);
            authService.checkAuthorizationV2("dailyquest", request, timestamp, security, msisdn);
            int current;
            List<Day> dayss = dailyQuestCollection.findAllDay();
            DailyQuestDay dailyQuestDay = dailyQuestCollection.findDailyQuestDayByMsisdn(msisdn);
            if (dailyQuestDay == null) {
                current = 0;
            } else {
                current = 0;
                List<Day> days = dailyQuestDay.getDays();

                for (Day day : days) {
                    if (day.isCheck() == true) {
                        current++;
                    }
                }
            }
            List<Mission> missions = new ArrayList<>();

            Mission mission1 = new Mission();
            ButtonMission buttonMission1 = dailyQuestCollection.findButton(1);
            mission1.setMissionTitle("Check-in 9days");
            mission1.setMaximum_progress(dayss.size());
            mission1.setCurrent_progress(current);
            mission1.setButtonMission(buttonMission1);
            if (current == 0) {
                mission1.setStart_color("#FD0389");
            } else if (current == 9) {
                mission1.setEnd_color("#FFE600");
            } else {
                mission1.setStart_color("#FD0389");
                mission1.setEncenter_color("");
            }
            missions.add(mission1);

            Mission mission2 = new Mission();
            ButtonMission buttonMission2 = dailyQuestCollection.findButton(2);
            TimeDailyQuest timeDaily = dailyQuestCollection.findTimeEvent(1);
            int a = gameDao.getUserGame(msisdn, timeDaily.getTimeStart(), timeDaily.getTimeEnd());
            if (a >= 2) {
                mission2.setCurrent_progress(2);
            } else {
                mission2.setCurrent_progress(a);
            }
            mission2.setMissionTitle("Play 2 matches in MINI Game");
            mission2.setMaximum_progress(2);
            mission2.setStart_color("#FD0389");
            mission2.setEncenter_color("");
            mission2.setButtonMission(buttonMission2);
            missions.add(mission2);

            Mission mission3 = new Mission();
            ButtonMission buttonMission3 = dailyQuestCollection.findButton(3);
            mission3.setMissionTitle("Buy any pack on Kakoak");
            mission3.setMaximum_progress(1);
            BuyPack buyPack = dailyQuestCollection.findByPackByMsisdn(msisdn);
            if (buyPack != null) {
                mission3.setCurrent_progress(1);
                mission3.setEnd_color("#FFE600");
            } else {
                mission3.setCurrent_progress(0);
                mission3.setStart_color("#FD0389");
            }
            mission3.setButtonMission(buttonMission3);
            missions.add(mission3);

            GrandQuest grandQuest = new GrandQuest();
            if (mission1.getCurrent_progress() == dayss.size() && mission2.getCurrent_progress() == 2 && mission3.getCurrent_progress() == 1) {
                if (dailyQuestCollection.findClaimUser(msisdn) == null) {
                    grandQuest.setClaimable(true);
                } else {
                    grandQuest.setClaimable(false);
                }
            } else grandQuest.setClaimable(false);
            grandQuest.setMb(150);
            grandQuest.setPoint(10);
            grandQuest.setMissions(missions);
            String[] nameImages = {"bg_btn_claim", "bg_point", "img_star", "btn_disable_claim"};
            List<DailyquestImage> images = dailyQuestCollection.findImage(nameImages);
            String[] ids = {"3", "7", "8", "11"};
            List<DailyquestText> text = dailyQuestCollection.findText(ids);
            Map<String, Object> map = new HashMap<>();
            map.put("domain", "http://cmskakoak.ringme.vn:8080/");
            map.put("images", images);
            map.put("text", text);
            map.put("errorCode", 0);
            map.put("desc", "Success");
            map.put("data", grandQuest);
            Long stop = System.currentTimeMillis();
            long time = stop - start;

            logger.info("Success | Execute Time:" + time);
            return ResponseEntity.ok().body(map);

    }

    @RequestMapping(value = {"claim"}, method = {RequestMethod.POST}, produces = {"application/json;charset=utf-8"})
    public ResponseEntity<?> Claim(@RequestParam("msisdn") String msisdn,
                                   @RequestParam("timestamp") long timestamp,
                                   @RequestParam(required = false, value = "security") String security,
                                   HttpServletRequest request
    ) {
        try {
            logger.info("[Claim]:msisdn=" + msisdn + "|timestamp=" + timestamp);
//            if (StringUtils.isNotEmpty(security)) {
//                authService.checkAuthenV2("dailyquest", secApi, timestamp, security, msisdn);
//            }
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy/MM/dd");
            Date d = new Date(timestamp);
            String now = formatter.format(d);

            String[] nameImages = {"bg_dialog_result", "btn_close", "bg_logo", "btn_checked_result", "btn_result"};
            List<DailyquestImage> images = dailyQuestCollection.findImage(nameImages);
            String[] ids = {"5", "6"};
            List<DailyquestText> text = dailyQuestCollection.findText(ids);
            AddDataUser(msisdn, "150");
            AddPointUser(msisdn, "10");
            ClaimDailyquest claimDailyquest = new ClaimDailyquest();
            claimDailyquest.setMsisdn(msisdn);
            claimDailyquest.setDate(now);
            claimDailyquest.setMb(150);
            claimDailyquest.setPoint(10);

            dailyQuestCollection.inserClaim(claimDailyquest);
            Map<String, Object> m = new HashMap<>();
            m.put("text", text);
            m.put("images", images);
            m.put("domain", "http://cmskakoak.ringme.vn:8080/");
            m.put("errorCode", 0);
            m.put("desc", "Success");
            m.put("mb", 200);
            m.put("point", 50);
            m.put("countdownTime", 0);

            // log data
            LogDataDaily logdata = new LogDataDaily();
            logdata.setMsisdn(msisdn);
            logdata.setMb(200);
            logdata.setPoint(50);
            logdata.setDate(now);
            dailyQuestCollection.insertLogData(logdata);

            return ResponseEntity.ok().body(m);

        } catch (Exception e) {
            logger.error("EXCEPTION|msisdn=" + msisdn + " |EXCEPTION:" + e.getMessage(), e);
            JsonObject obj = new JsonObject();
            obj.addProperty("errorCode", -1);
            obj.addProperty("desc", "Fail");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(obj);
        }
    }


    private long CountTime(long time) {
        try {
            Date datefrommilis = new Date(time);
            String s = " 00:00:00";
            String s1 = new SimpleDateFormat("yyyy-MM-dd").format(datefrommilis);
            s1 += s;
            long datestart = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss").parse(s1).getTime();
            long result = 86400000 + datestart - time;
            return result;
        } catch (Exception e) {
            logger.error("Erorr:" + e.getMessage(), e);
        }
        return time;
    }

    public void AddDataUser(String msisdn, String mb) {
        JSONParser parser = new JSONParser();
        String JsonBody = "{\"phoneNumber\":\"_TO_\",\"numDay\":\"VALID_DAY_NUMBER\",\"numData\":\"_MB_NUMBER_\"}";
        JsonBody = JsonBody.replace("_TO_", msisdn)
                .replace("VALID_DAY_NUMBER", "3")
                .replace("_MB_NUMBER_", mb);
        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<String>(JsonBody, headers);
        String response = restTemplate.postForObject("http://10.226.44.87:8888/apivas/addData", entity, String.class);
        callWriteLogEvent(msisdn, mb, "EVENT_REWARD_DATA");
        try {
            JSONObject jsonObject = (JSONObject) parser.parse(response);
            Long responseCode = (Long) jsonObject.get("responseCode");
            logger.info("---> responseMB: " + response);
//            callWriteLogEvent(msisdn, mb, "EVENT_REWARD_DATA");
        } catch (ParseException e) {
            logger.error("REWARD_FOR_NEW_USER|ERROR: " + e.toString(), e);
        }

    }

    public void AddPointUser(String msisdn, String point) {
        JSONParser parser = new JSONParser();
        String JsonBody = "{\"isdn\":\"_TO_\",\"transTypeId\":\"_TypeId_\",\"pointAmount\":\"_point_\",\"transId\":\"_transId_\",\"pointId\":\"_pointId_\",\"userSystem\":\"_user_\"}";
        JsonBody = JsonBody.replace("_TO_", msisdn)
                .replace("_TypeId_", "1000040")
                .replace("_point_", point)
                .replace("_transId_", "16085539609938852")
                .replace("_pointId_", "1000001")
                .replace("_user_", "AddPointGameKakoak");
        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<String>(JsonBody, headers);
        String response = restTemplate.postForObject("http://10.226.39.40:8082/loyaltyPointService/adjustAccountPoint", entity, String.class);
        logger.info("Respone:" + response);
        callWriteLogEvent(msisdn, point, "EVENT_REWARD_POINT");
        try {
            JSONObject jsonObject = (JSONObject) parser.parse(response);
            Long responseCode = (Long) jsonObject.get("responseCode");
            logger.info("---> responsePoint: " + response);
//            callWriteLogEvent(msisdn, point, "EVENT_REWARD_POINT");
        } catch (ParseException e) {
            logger.error("REWARD_FOR_NEW_USER|ERROR: " + e.toString(), e);
        }
    }

    public int CheckPlayGame(String msisdn, String timeStart, String timeEnd) {
        String JsonBody = "{\"msisdn\":\"_msisdn_\",\"startDate\":\"_start_\",\"endDate\":\"_end_\"}";
        JsonBody = JsonBody.replace("_msisdn_", msisdn)
                .replace("_start_", timeStart)
                .replace("_end_", timeEnd);
        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        logger.info("JsonBody:" + JsonBody);
        HttpEntity<String> entity = new HttpEntity<String>(JsonBody, headers);
        String response = restTemplate.postForObject("http://10.226.40.158:8187/RingMeAPI/gamehtml5/checkUserGame", entity, String.class);
        logger.info("Respone:" + response);
        int count = Integer.parseInt(response);
        return count;
    }

    public void callWriteLogEvent(String msisdn, String nameAction, String eventName) {
        String url = "http://10.226.234.51:8866/kakoaklogevent/apikakoak/v1/logevent?timestamp=_timestamp_&" +
                "event_name=_eventName_&name_action=a&platform=Backend&uuid=_msisdn_&networkType=WIFI" +
                "&revision=16102&time_using=_nameAction_&first_using_date=0&token=_token_";
        String key = "ringme";
        String input = eventName + "Android" + msisdn + "16102" + key;
        String token = getSHAHash(input);
        long timestamp = System.currentTimeMillis();
        url = url.replace("_timestamp_", String.valueOf(timestamp))
                .replace("_eventName_", eventName)
                .replace("_nameAction_", nameAction)
                .replace("_msisdn_", msisdn)
                .replace("_token_", token);
        logger.info(url);
        System.out.println(url);
        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        String jsonBody = "";
        HttpEntity<String> entity = new HttpEntity<String>(jsonBody, headers);
        String response = restTemplate.postForObject(url, entity, String.class);
        logger.info("Respone_log:" + response);
    }

    public String getSHAHash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] messageDigest = md.digest(input.getBytes());
            return convertByteToHex(messageDigest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public String convertByteToHex(byte[] data) {
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < data.length; i++) {
            sb.append(Integer.toString((data[i] & 0xff) + 0x100, 16).substring(1));
        }
        return sb.toString();
    }


}


