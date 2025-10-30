package com.ringme.superapp.api.feature.luckywheel.service;

import com.ringme.superapp.api.feature.luckywheel.dao.MissionDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.Mission;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.List;

@Service
public class MissionService {
    private static final Logger logger = LogManager.getLogger(MissionService.class);

    @Autowired
    MissionDao dao;

    public Mission getMissionInfo (Long id) {
        Mission mission = new Mission();
        try {
            mission = dao.getMissionInfo(id);
            return mission;
        } catch (Exception e) {
            logger.info("Exception: ", e);
        }
        return mission;
    }

    public List<Mission> getListMissionActive (Integer typeMission) {
        List<Mission> mission = new ArrayList<>();
        try {
            mission = dao.getListMissionActive(typeMission);
            return mission;
        } catch (Exception e) {
            logger.info("Exception: ", e);
        }
        return mission;
    }

    public List<Mission> getListMission () {
        List<Mission> mission = new ArrayList<>();
        try {
            mission = dao.getListMission();
            return mission;
        } catch (Exception e) {
            logger.info("Exception: ", e);
        }
        return mission;
    }

    public Mission getMissionInfo (String name) {
        Mission mission = new Mission();
        try {
            mission = dao.getMissionInfo(name);
            return mission;
        } catch (Exception e) {
            logger.info("Exception: ", e);
        }
        return mission;
    }

    public Mission getMissionInfoV2 (String name, Integer amount) {
        Mission mission = new Mission();
        try {
            mission = dao.getMissionInfoV2(name, amount);
            return mission;
        } catch (Exception e) {
            logger.info("Exception: ", e);
        }
        return mission;
    }
}
