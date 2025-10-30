package com.ringme.superapp.api.feature.luckywheel.task;

import com.ringme.superapp.api.feature.luckywheel.MessageService;
import com.ringme.superapp.api.feature.luckywheel.service.TurnsManager;
import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;

public class PushMessageAllUserTask implements Callable<Boolean> {
    private static final Logger logger = LogManager.getLogger(PushMessageAllUserTask.class);
    private static final String LOG_PREFIX = "[PushMessageAllUserTask] ";

    private String message = "Konvida kolega no familia installa aplikasaun Kakoak, sei simu bonus dadus Internet GRATIS 500 MB ba ita no ema neebe ita konvida, bonus validu loron 1. Installa agora iha nee http://kakoak.tls.tl";

    private MessageService messageService;
    private TurnsManager turnsManager;
    private int turn;

    public PushMessageAllUserTask(TurnsManager turnsManager, int turn, MessageService messageService) {
        this.messageService = messageService;
        this.turnsManager = turnsManager;
        this.turn = turn;
    }

    @Override
    public Boolean call() {
        try {
            String filePath = "/u01/app/supersim/dev-tomcat-deploy/user_active.txt";
            List<String> list = FileUtils.readLines(new File(filePath));
            String msg = message;
            for (String msisdn : list) {
                logger.info(LOG_PREFIX + "|msisdn= " + msisdn);
                messageService.sentSMS(msisdn, msg);
            }

//            String filePath = "/u01/app/supersim/dev-tomcat-deploy/user_active.txt";
//            List<String> list = FileUtils.readLines(new File(filePath));
//            String msg = String.format(message, turn);
//            for (String msisdn : list) {
//                turnsManager.getTurnRemain(msisdn);
//                turnsManager.incrementTurnPaid(msisdn, turn);
//
//                logger.info(LOG_PREFIX + "|msisdn= " + msisdn);
//                messageService.sentSMS(msisdn, msg);
//                messageService.sendOA(msisdn, msg);
//            }
        } catch (Exception e) {
            logger.error(LOG_PREFIX + " ERROR Push message = " + message
                    + ", time push= " + new Date() + " | ERROR " + e.getMessage(), e);
            return false;
        }
        return true;
    }
}
