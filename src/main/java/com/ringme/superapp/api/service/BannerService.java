package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.GameDao;
import com.ringme.superapp.api.dao.mysql.entity.Game_Html5;
import com.ringme.superapp.api.dao.mysql.entity.telemor.AppBanner;
import com.ringme.superapp.api.dao.mysql.telemor.BannerDao;
import com.ringme.superapp.api.dto.layout.LayoutBanner;
import com.ringme.superapp.api.utils.ReengCode;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class BannerService {
    @Autowired
    private RedisService redisService;
    @Autowired
    private BannerDao bannerDao;
    @Autowired
    private GameDao gameDao;
    @Autowired
    private AppConfig appConfig;
    private static final Logger logger = LogManager.getLogger(BannerService.class);

    public Game_Html5 getGamehtml(int gameid) {
        String key = String.format("GameHtml5:%s", gameid);
        Game_Html5 game = new Game_Html5();
        String redisResult = "";
        long start = System.currentTimeMillis();
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
        } catch (Exception e) {
            logger.error("getGameHtml5|Exception|" + e.getMessage(), e);
            redisResult = "";
        }
        if (StringUtils.isEmpty(redisResult)) {
            game = gameDao.getGame(gameid);
            if (game != null) {
                redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(game));
                redisService.getRedisUICluster().expire(key, 1, TimeUnit.HOURS);
                long proc = System.currentTimeMillis() - start;
                logger.info("getGameHtml5|PutDATAToRedis|Key|" + key + "|ExecuteTime|" + proc);
            }
        } else {
            game = new Gson().fromJson(redisResult, Game_Html5.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("getGameHtml5|GetDATAFromRedis|Key|" + key + "|ExecuteTime|" + proc);
        }
        return game;
    }

    public JsonObject getBannerHome(String msisdn, String position) throws UnsupportedEncodingException {
        List<AppBanner> list = new ArrayList<>();
        String key = "ListBanner:" + position;
        String redisResult = "";
        long start = System.currentTimeMillis();
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
        } catch (Exception e) {
            logger.error("getBannerHome|Exception|" + e.getMessage(), e);
            redisResult = "";
        }
        if (StringUtils.isEmpty(redisResult)) {
            list = bannerDao.loadAppBannerHome(position);
            if (list.size() > 0) {
                redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(list));
                redisService.getRedisUICluster().expire(key, 2, TimeUnit.HOURS);
                long proc = System.currentTimeMillis() - start;
                logger.info("getBannerHome|PutDATAToRedis|Msisdn|" + msisdn + "|Key|" + key + "|ExecuteTime|" + proc);
            }
        } else {
            list = new Gson().fromJson(redisResult, new TypeToken<List<AppBanner>>() {
            }.getType());
            long proc = System.currentTimeMillis() - start;
            logger.info("getBannerHome|GetDATAFromRedis|Msisdn|" + msisdn + "|Key|" + key + "|ExecuteTime|" + proc);
        }
        JsonObject jobResult = ReengCode.SUCCESSFUL.getOtpJsonObj();
        jobResult.add("result", new Gson().toJsonTree(list));
        return jobResult;
    }

    public Map<String, Object> getBannerHomeV2(String msisdn, String position, Integer page, Integer size) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<LayoutBanner> layoutBanners = bannerDao.loadAppBannerHomeV2(position, page, size);
            result.put("code", 200);
            result.put("message", "Success");
            result.put("data", layoutBanners);
        } catch (Exception e) {
            logger.error("Exception: {}", e.getMessage(), e);
            result.put("code", 500);
            result.put("message", "Error in server");
        }
        return result;
    }
}
