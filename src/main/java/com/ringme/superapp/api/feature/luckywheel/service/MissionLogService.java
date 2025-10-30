package com.ringme.superapp.api.feature.luckywheel.service;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.feature.luckywheel.dao.MissionDao;
import com.ringme.superapp.api.feature.luckywheel.dao.MissionLogDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.Mission;
import com.ringme.superapp.api.feature.luckywheel.dao.model.MissionDetail;
import com.ringme.superapp.api.feature.luckywheel.dao.model.MissionLog;
import com.ringme.superapp.web.common.CacheMapKeyName;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class MissionLogService {
    private static final Logger logger = LogManager.getLogger(MissionLogService.class);

    @Autowired
    MissionLogDao dao;

    @Autowired
    MissionDao missionDao;

    @Autowired
    MissionService missionService;
    @Autowired
    MissionDetailService missionDetailService;
    @Autowired
    AppConfig appConfig;

    public void loginApp (String msisdn, String eventName) {
        // Khi vào màn detail nhiệm vụ hằng ngày coi như thực hiện nhiệm vụ login app thành công
        logger.info("loginApp => msisdn: {}; eventName: {};", msisdn, eventName);

        MissionLog missionLog = new MissionLog();
        missionLog.setMsisdn(msisdn);
        Mission mission = missionDao.getMissionInfo(eventName);
        if (mission == null) {
            missionLog.setMissionId(null);
            missionLog.setNote("Task does not exist");
            missionLog.setStatus(0);
        } else {
            missionLog.setMissionId(mission.getId());
            missionLog.setStatus(1);
        }
        missionLog.setTimeOfExecution(0);
        missionLog.setAmount(0);
        missionLog.setCreatedAt(new Date());

        int checkInsert = dao.insertMissionLog(missionLog);

        if(checkInsert == -1) {
            logger.warn("loginApp | insertMissionLog | Insert error");
        }
    }

    public List<MissionLog> getListLogInfo (String msisdn, String date) {
        List<MissionLog> list = new ArrayList<>();
        try {
            return dao.getListLogSuccessInfo(msisdn, date);
        } catch (Exception e) {
            logger.warn("Exeption: ", e);
        }
        return list;
    }

    public List<MissionLog> getListLogInfoV2 (Long id, String msisdn, Long missionId, String date) {
        List<MissionLog> list = new ArrayList<>();
        try {
            return dao.getListLogSuccessInfoV2(id, msisdn, missionId, date);
        } catch (Exception e) {
            logger.warn("Exeption: ", e);
        }
        return list;
    }

    public void insertMissionLog (String timeUsing, String uuid, String eventName, Integer amount) {
        try {
            logger.info("insertMissionLog => timeUsing: {}; uuid: {}; eventName: {}; amount: {};",
                    timeUsing, uuid, eventName, amount);

            MissionLog missionLog = new MissionLog();
            missionLog.setMsisdn(uuid);
            Mission mission = missionService.getMissionInfo(eventName);
            if (mission == null) {
                missionLog.setMissionId(null);
                missionLog.setNote("Task does not exist");
                missionLog.setStatus(0);
            } else {
                missionLog.setMissionId(mission.getId());
                missionLog.setStatus(1);
            }
            missionLog.setTimeOfExecution(Integer.parseInt(timeUsing));
            missionLog.setAmount(amount);
            missionLog.setCreatedAt(new Date());

            dao.insertMissionLog(missionLog);
        } catch (Exception e) {
            logger.warn("Exception: ", e);
        }
    }

    public void insertMissionLogAndPlusSpin (String timeUsing, String uuid, String eventName, Integer amount, String createdAt) {
        try {
            logger.info("insertMissionLog => timeUsing: {}; uuid: {}; eventName: {}; amount: {}; createdAt: {};",
                    timeUsing, uuid, eventName, amount, createdAt);

            MissionLog missionLog = new MissionLog();
            missionLog.setMsisdn(uuid);
            missionLog.setTimeOfExecution(Integer.parseInt(timeUsing));
            missionLog.setAmount(amount);

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date date = dateFormat.parse(createdAt);
            missionLog.setCreatedAt(date);

            Mission mission = missionService.getMissionInfoV2(eventName, amount);

            if (mission == null) {
                missionLog.setMissionId(null);
                missionLog.setNote("Task does not exist");
                missionLog.setStatus(0);
            } else {
                missionLog.setMissionId(mission.getId());
                missionLog.setStatus(1);
            }

            //Add Log
            Long idMissionLog = dao.insertMissionLogV2(missionLog);
            missionLog.setId(idMissionLog);

            //Plus spin
            if(mission != null) {
                plusSpinBeforeAddMissionLog(missionLog);
            }
        } catch (Exception e) {
            logger.warn("Exception: ", e);
        }
    }

    public void plusSpinBeforeAddMissionLog (MissionLog missionLog) {
        //Lấys log vừa ghi
//        MissionLog missionLog1 = dao.getMissionLogInfo(missionLog.getMsisdn(), missionLog.getMissionId(), missionLog.getCreatedAt());

        //Gọi api công spin cho nhiệm vụ mua data
//        getAPI(appConfig.getCountSpinsAPIUrl() + "?id=" + missionLog.getId() + "&msisdn=" + URLEncoder.encode(missionLog.getMsisdn()) + "&missionId=" + missionLog.getMissionId());

        LocalDate currentDate = LocalDate.now();
        // Định dạng ngày theo chuẩn "yyyy-MM-dd"
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String formattedDate = currentDate.format(formatter);
        missionDetailService.getReceiveGiftInfoV2 (missionLog.getId(), missionLog.getMsisdn(), missionLog.getMissionId(), formattedDate);
    }

//    public void getAPI(String url){
//        try {
//            logger.info("getAPI| url: {};", url);
//            //get API clear cache
//            RestTemplate restTemplate = new RestTemplate();
//            // Set headers
//            HttpHeaders headers = new HttpHeaders();
//            headers.setContentType(MediaType.APPLICATION_JSON);
//            // Set request body
//            Map<String, Object> requestBody = new HashMap<>();
//            // Create the request entity
//            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
//            // Send POST request
//            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
//            logger.info("getAPI response: " + response);
//        } catch (Exception e) {
//            logger.error("Error getAPI response: " + e.getMessage());
//        }
//    }
}
