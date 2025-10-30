package com.ringme.superapp.api.feature.luckywheel.queue;

import com.google.gson.Gson;
import com.rabbitmq.client.Channel;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.feature.luckywheel.MessageService;
import com.ringme.superapp.api.feature.luckywheel.dao.LuckyWheelDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.LuckyWheelInfo;
import com.ringme.superapp.api.feature.luckywheel.service.LuckyWheelService;
import com.ringme.superapp.api.feature.luckywheel.service.TurnsManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;

public class AddTurnListener {
    private static final Logger logger = LogManager.getLogger(AddTurnListener.class);

    @Autowired
    private LuckyWheelDao luckyWheelDao;
    @Autowired
    private TurnsManager turnsManager;
    @Autowired
    private MessageService messageService;
    @Autowired
    private LuckyWheelService luckyWheelService;
    @Autowired
    private Configuration4Burundi configuration4Timor;

    private void init() {
    }

    public void onMessage(Message message, Channel channel) throws IOException {
        String messageBody = new String(message.getBody());
        try {
            logger.info("Read LuckyWheel OA queue: " + messageBody);
            Gson gson = new Gson();
            AddTurnDto oa = gson.fromJson(messageBody, AddTurnDto.class);
            //OFF ADD TURN
//            boolean checkMsisdn = configuration4Timor.getCHECK_ADD_TURN.contains(oa.getMsisdn());
//            logger.info("Check Msisdn|" + checkMsisdn);
            if (oa.getMsisdn() != null
//                    && configuration4Timor.getCHECK_ADD_TURN.contains(oa.getMsisdn())
            ) {
                LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(oa.getMsisdn());
                int turn = 0;
                if ("BUY_TURN".equals(oa.getSrc())) {
                    turnsManager.getTurnRemain(oa.getMsisdn(), info);
                    turn = turnsManager.incrementTurnPaid(oa.getMsisdn(), oa.getTurn());
                    // Sent SMS
                    String msg = "Ita ho susesu sosa tempu %s halimar Lucky Spin game iha aplikasaun Kakoak, folin %s. Info klaru: http://kakoak.tls.tl/luckywheel/ Obrigadu!.";
                    msg = String.format(msg, oa.getTurn(), "$" + oa.getPrice());
                    messageService.sentSMS(oa.getMsisdn(), msg);
                    messageService.sendOA(oa.getMsisdn(), msg);
                    luckyWheelDao.insertBuyTurnLog(oa.getMsisdn(), oa.getTurn(), Float.valueOf(oa.getPrice()));
                } else if ("TOPUP".equals(oa.getSrc())) {
                    logger.info("Check TOPUP|Msisdn|" + oa.getMsisdn());
                    turnsManager.getTurnRemain(oa.getMsisdn(), info);
                    turn = turnsManager.incrementTurnPaid(oa.getMsisdn(), oa.getTurn());
                    // Sent SMS
//                    String msg = "Ita hetan bonus tempu dala %s halimar Lucky Spin iha aplikasaun Kakoak husi karregamentu pulsa. Info klaru: http://kakoak.tls.tl/luckywheel/";
//                    msg = String.format(msg, oa.getTurn());
//                    messageService.sentSMS(oa.getMsisdn(), msg);
//                    messageService.sendOA(oa.getMsisdn(), msg);
                    luckyWheelService.sendOALuckyWheel(oa.getMsisdn(), LuckyWheelService.TYPE_CHARGE, String.valueOf(oa.getTurn()));
                } else if ("BY_PACKAGE".equals(oa.getSrc())) {
                    logger.info("Check PACKAGE|Msisdn|" + oa.getMsisdn());
                    turnsManager.getTurnRemain(oa.getMsisdn(), info);
                    turn = turnsManager.incrementTurnPaid(oa.getMsisdn(), oa.getTurn());
                    // Sent SMS
//                    String msg = "Ita hetan bonus tempu dala %s halimar Lucky Spin iha aplikasaun Kakoak husi karregamentu %s. Info klaru: http://kakoak.tls.tl/luckywheel/";
//                    msg = String.format(msg, oa.getTurn(), oa.getVasPackage());
//                    messageService.sentSMS(oa.getMsisdn(), msg);
//                    messageService.sendOA(oa.getMsisdn(), msg);
                    luckyWheelService.sendOALuckyWheel(oa.getMsisdn(), LuckyWheelService.TYPE_PACKAGE, String.valueOf(oa.getTurn()));
                }
                logger.info("AddTurn|Msisdn|" + oa.getMsisdn() + "|Turn Add|" + oa.getTurn() + "|Total Turn|" + (turn + oa.getTurn()));
            }
        } catch (Exception e) {
            logger.error("Read LuckyWheel OA queue: |" + e.getMessage(), e);
        }
    }

}
