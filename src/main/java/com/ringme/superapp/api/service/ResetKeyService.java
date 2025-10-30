package com.ringme.superapp.api.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;

@Service
public class ResetKeyService {
    private static final Logger logger = LogManager.getLogger(ResetKeyService.class);
    @Autowired
    private RedisService redisService;

    public void resetKeyLuckyWheel() {
        try {

            String date = new SimpleDateFormat("yyyyMMdd").format(new Date());
            String key = "lw5:reward:%s:%s";
            for (int i = 1; i <= 8; i++) {
                String keyReset = String.format(key, date, i);
                redisService.getRedisUICluster().opsForValue().set(keyReset, "0");
                logger.info("resetKeyLuckyWheel|Reset|Key|" + keyReset);
            }
        } catch (Exception e) {
            logger.error("resetKeyLuckyWheel|Exception|" + e.getMessage(), e);
        }
    }
}
