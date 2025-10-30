package com.ringme.superapp.api.feature.luckywheel.task;

import com.ringme.superapp.api.feature.luckywheel.MessageService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Date;
import java.util.concurrent.Callable;

public class PushMessageTask implements Callable<Boolean> {
    private static final Logger logger = LogManager.getLogger(PushMessageTask.class);
    private static final String LOG_PREFIX = "[PushMessageTask] ";

    private String msisdn;
    private String message;
    private MessageService messageService;

    public PushMessageTask(String msisdn, String msg, MessageService messageService) {
        this.message = msg;
        this.messageService = messageService;
        this.msisdn = msisdn;
    }

    @Override
    public Boolean call() {
        try {
            messageService.sentSMS(msisdn, message);
            messageService.sendOA(msisdn, message);
        } catch (Exception e) {
            logger.error(LOG_PREFIX + " ERROR Push message to msisdn= " + msisdn + ", message= " + message
                    + ", time push= " + new Date() + " | ERROR " + e.getMessage(), e);
            return false;
        }
        return true;
    }
}
