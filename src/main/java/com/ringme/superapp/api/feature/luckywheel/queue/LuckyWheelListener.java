package com.ringme.superapp.api.feature.luckywheel.queue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ringme.superapp.api.feature.luckywheel.dao.LuckyWheelDao;
import com.ringme.superapp.api.feature.luckywheel.service.ConfigLoader;
import com.ringme.superapp.api.service.RedisService;
import lombok.extern.log4j.Log4j2;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Date;
import java.util.Map;
import java.util.Set;

@Component
@Log4j2
public class LuckyWheelListener {
    private static final Logger logger = LogManager.getLogger(LuckyWheelListener.class);

    @Autowired
    private LuckyWheelDao luckyWheelDAO;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ConfigLoader configLoader;

    private void init() {
    }

    @RabbitListener(queues = "${rabbitmq.queue.lucky-wheel-log}")
    public void onMessage(Message message) throws IOException {
        String messageBody = new String(message.getBody());
        logger.info("Read LuckyWheel queue: " + messageBody);
        // clear cache
        Map<String, Object> map = new ObjectMapper().readValue(messageBody, Map.class);
        String msisdn = (String) map.get("msisdn");
        String key = "rc24h::lw_his:" + configLoader.getCurrentCampaign() + ':' + msisdn + "*";
        Set<String> strings = redisService.getRedisUICluster().keys(key);
        log.info("LuckyWheelListener|Msisdn|" + msisdn + "|Keys|" + key + "|" + strings);
        redisService.getRedisUICluster().delete(strings);
        // clear cache number reward
        key = "rc24h::lw_num_reward:" + configLoader.getCurrentCampaign() + ':' + msisdn;
        redisService.getRedisUICluster().delete(key);
        long createdAt = (long) map.get("createdAt");
        luckyWheelDAO.increaseCurrentRewardNum((String) map.get("rewardKey"));
        luckyWheelDAO.insertSpinningLog((String) map.get("msisdn"),
                (Integer) map.get("rewardId"),
                (String) map.get("rewardKey"),
                (Integer) map.get("turnRemain"),
                (String) map.get("note"),
                new Date(createdAt),
                (Integer) map.get("status"));
    }

}
