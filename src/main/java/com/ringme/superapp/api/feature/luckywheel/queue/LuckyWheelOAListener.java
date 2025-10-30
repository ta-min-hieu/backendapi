package com.ringme.superapp.api.feature.luckywheel.queue;

import com.google.gson.Gson;
import com.ringme.superapp.api.feature.luckywheel.service.LuckyWheelService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;

public class LuckyWheelOAListener {
    private static final Logger logger = LogManager.getLogger(LuckyWheelOAListener.class);

    @Autowired
    private LuckyWheelService luckyWheelService;

    private void init() {
    }

//    @RabbitListener(queues = "lw_accept_invitation")
    public void onMessage(Message message) throws IOException {
        String messageBody = new String(message.getBody());
        try {
            logger.info("Read LuckyWheel OA queue: " + messageBody);
            Gson gson = new Gson();
            OAMessageDto oa = gson.fromJson(messageBody, OAMessageDto.class);

            if (oa.getFrom() != null) {
                if ("OA".equals(oa.getService())) {
//                    String bodyMessage = oa.getBody();
//                    if (bodyMessage == null || StringUtils.isEmpty(bodyMessage.trim())) {
//                        return;
//                    }
//                    luckyWheelInviteService.processOAMessage(oa.getFrom(), bodyMessage.trim());
                } else if ("NEWUSER".equals(oa.getService())) {
                    luckyWheelService.addTurnForNewUser(oa.getFrom());
                }
            }
        } catch (Exception e) {
            logger.error("Read LuckyWheel OA queue: |" + e.getMessage(), e);
        }
    }

}
