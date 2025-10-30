package com.ringme.superapp.api.feature.luckywheel.task;

import com.ringme.superapp.api.feature.luckywheel.MessageService;
import com.ringme.superapp.api.feature.luckywheel.dao.LuckyWheelDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.LuckyWheelInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;

public class RemindMessageTask implements Callable<Boolean> {
    private static final Logger logger = LogManager.getLogger(RemindMessageTask.class);
    private static final String LOG_PREFIX = "[RemindMessageTask] ";

    private String message = "Ita iha tempu dulas %s iha Lucky Spin. Favor loke aplikasaun Kakoak hodi halimar game no manan premiu atraitivu oi-oin ou asesu: https://cdn-my.lumitel.bi/lucky_spin/rules.html";

    private MessageService messageService;
    private LuckyWheelDao luckyWheelDao;

    public RemindMessageTask(LuckyWheelDao luckyWheelDao, MessageService messageService) {
        this.messageService = messageService;
        this.luckyWheelDao = luckyWheelDao;
    }

    @Override
    public Boolean call() {
        try {
            List<LuckyWheelInfo> list = luckyWheelDao.getListRemind();
            logger.info(LOG_PREFIX + "|list= " + list.size());
            for (LuckyWheelInfo info : list) {
                int turn = info.getTurnFree() + info.getTurnExtra();
                String msisdn = info.getMsisdn();
                String msg = String.format(message, turn);

                logger.info(LOG_PREFIX + "|msisdn= " + msisdn);
                messageService.sentSMS(msisdn, msg);
                messageService.sendOA(msisdn, msg);
            }
        } catch (Exception e) {
            logger.error(LOG_PREFIX + " ERROR Push message = " + message
                    + ", time push= " + new Date() + " | ERROR " + e.getMessage(), e);
            return false;
        }
        return true;
    }
}
