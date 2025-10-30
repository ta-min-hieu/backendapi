package com.ringme.superapp.api.queue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.ringme.superapp.api.feature.luckywheel.service.MissionLogService;
import com.ringme.superapp.api.queue.dto.ListenLog;
import com.ringme.superapp.api.queue.dto.RegisterPackageLog;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Log4j2
public class ListenLogQueue {
    @Autowired
    MissionLogService service;

    @RabbitListener(queues = "${queue.mission.listen}")
    public void saveListeningLogToMissionLog(ListenLog item) {
        try {
            log.debug("saveListeningLogToMissionLog|" + new Gson().toJson(item));
            service.insertMissionLog("0", item.getUserId(), "EVENT_PLAY_SONG", 0);
        } catch (Exception ex) {
            log.error("saveListeningLogToMissionLog|" + ex.getMessage(), ex);
        }
    }

    @RabbitListener(queues = "${queue.mission.register.package}")
    public void saveRegisterPackageLogToMissionLog(String jsonString) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            RegisterPackageLog item = objectMapper.readValue(jsonString, RegisterPackageLog.class);

            log.info("saveRegisterPackageLogToMissionLog|" + item);
            String evenName = "";
            String user = formatMsisdn(item.getMsisdn());
            Integer amount = (int) Double.parseDouble(item.getAmount_init());;

            if (item.getPackage_type().equals("DATA")) {
                evenName = "EVENT_BUY_PACKAGES_DATA";
            } else if (item.getPackage_type().equals("TOPUP")) {
                evenName = "EVENT_TOPUP_CARD";
            }

            service.insertMissionLogAndPlusSpin("0", user, evenName, amount, item.getCreated_at());
        } catch (Exception ex) {
            log.error("saveRegisterPackageLogToMissionLog|" + ex.getMessage(), ex);
        }
    }

    private String formatMsisdn(String msisdn) {
        msisdn = msisdn.replaceAll(" ", "");
        if (msisdn.startsWith("257")) {
            msisdn = "+" + msisdn;
        } else if (msisdn.length() == 8) {
            msisdn = "+257" + msisdn;
        }
        return msisdn;
    }
}
