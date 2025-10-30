package com.ringme.superapp.api.feature.luckywheel.service;

import com.ringme.superapp.api.feature.luckywheel.dao.UserMissionDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.UserMission;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Calendar;
import java.util.Date;

@Service
public class UserMissionService {
    private static final Logger logger = LogManager.getLogger(UserMissionService.class);

    @Autowired
    UserMissionDao dao;

    public Integer getValueSpinInfo (String msisdn) {
        try {
            UserMission userMission = dao.getUserMissionInfo(msisdn);

            if (userMission == null) {
                dao.createUserMissionInfo(msisdn);
                return 0;
            }

            if (!isSameDay(userMission.getDate(), new Date())) {
                dao.updateValueNewDay(userMission.getId(), 0, new Date());
                return 0;
            }

            return userMission.getValue();
        } catch (Exception e) {
            logger.info("Exception: ", e);
        }
        return 0;
    }

    // Kiểm tra nếu hai ngày là cùng một ngày
    private boolean isSameDay(Date date1, Date date2) {
        Calendar cal1 = Calendar.getInstance();
        Calendar cal2 = Calendar.getInstance();

        // Đặt thời gian của cả hai lịch về 00:00:00
        cal1.setTime(date1);
        cal2.setTime(date2);

        cal1.set(Calendar.HOUR_OF_DAY, 0);
        cal1.set(Calendar.MINUTE, 0);
        cal1.set(Calendar.SECOND, 0);
        cal1.set(Calendar.MILLISECOND, 0);

        cal2.set(Calendar.HOUR_OF_DAY, 0);
        cal2.set(Calendar.MINUTE, 0);
        cal2.set(Calendar.SECOND, 0);
        cal2.set(Calendar.MILLISECOND, 0);

        logger.info("return: {};", cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH) &&
                cal1.get(Calendar.DAY_OF_MONTH) == cal2.get(Calendar.DAY_OF_MONTH));

        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH) &&
                cal1.get(Calendar.DAY_OF_MONTH) == cal2.get(Calendar.DAY_OF_MONTH);
    }
}
