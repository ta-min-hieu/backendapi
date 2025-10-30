package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.config.IKey;
import com.ringme.superapp.api.dao.mysql.GameDao;
import com.ringme.superapp.api.dao.mysql.entity.Game_By_Category;
import com.ringme.superapp.api.dao.mysql.entity.Game_Category;
import com.ringme.superapp.api.dao.mysql.entity.Game_Highscore;
import com.ringme.superapp.api.dao.mysql.entity.Game_Html5;
import com.ringme.superapp.api.dao.mysql.payment.MiniAppDao;
import com.ringme.superapp.api.dao.solr.GameRepository;
import com.ringme.superapp.api.dto.layout.LayoutGame;
import com.ringme.superapp.api.dto.layout.LayoutMiniApp;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
@Log4j2
public class GameHtmlService {
    @Autowired
    private GameDao dao;
    @Autowired
    private RedisService redisService;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private GameRepository gameRepository;
    @Autowired
    private MiniAppDao miniAppDao;

    public List<Game_By_Category> getListGame_Category() {
        List<Game_By_Category> list = dao.getListGameCategory();
//        String LOG_PFIX_METHOD = "getListGameCategory";
//        String key = LOG_PFIX_METHOD;
//        Object resultRedis = "";

//        try { // get data from redis
//            resultRedis = (Object) redisService.getRedisUICluster().opsForHash().get(key, "result");
//            //log.info("getListGameCategory|DATA|Redis|" + resultRedis);
//        } catch (Exception ex) {
//            log.error(LOG_PFIX_METHOD + "|ERROR", ex);
//            resultRedis = "";
//        }
//        if (ObjectUtils.isEmpty(resultRedis)) { // check data from redis // if null
//            list = dao.getListGameCategory();
//            if (list.size() > 0) {
//                redisService.getRedisUICluster().opsForHash().put(key, "result", new Gson().toJson(list));
//                redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
//                long proc = System.currentTimeMillis() - start;
//                log.info(LOG_PFIX_METHOD + "|PutDATAToRedis|Key|" + key + "|ExecuteTime|" + proc);
//            }
//        } else {
//            list = new Gson().fromJson(resultRedis.toString(), new TypeToken<List<Game_By_Category>>() {
//            }.getType());
//            long proc = System.currentTimeMillis() - start;
//            log.info(LOG_PFIX_METHOD + "|GetDATAFromRedis|Key|" + key + "|ExecuteTime|" + proc);
//        }
        for (Game_By_Category game : list) {
            String link = game.getGameHtml5().getLink();
            String banner = game.getGameHtml5().getBanner();
            String icon = game.getGameHtml5().getIcon();
            String font = game.getGameHtml5().getFont();
            //set domain
            game.getGameHtml5().setLink(appConfig.getDomain_game_html5() + link);
            game.getGameHtml5().setBanner(appConfig.getDomain_game_html5_media() + banner);
            game.getGameHtml5().setIcon(appConfig.getDomain_game_html5_media() + icon);
            game.getGameHtml5().setFont(appConfig.getDomain_game_html5_media() + font);
        }
        return list;
    }

    public List<Game_Html5> getListGameByCategory(int offset, int limit, String category) {
        // fix paging
        if (limit < 10) {
            limit = 10;
        }
        List<Game_Html5> list = dao.getListGameByCategory(offset, limit, category);
//        String Log_name = "getListGameByCategory";
//        String key = String.format(Game_IKey.Redis_Game_By_Category, offset, limit, category);
//        String resultRedis = "";
//        long start = System.currentTimeMillis();
//        try { // get data from redis
//            resultRedis = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
//        } catch (Exception ex) {
//            log.error(Log_name + "|ERROR|", ex.getMessage(), ex);
//            resultRedis = "";
//        }
//        if (StringUtils.isEmpty(resultRedis)) { // check data from redis // if null
//            list = dao.getListGameByCategory(offset, limit, category);
//            if (list.size() > 0) {
//                redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(list));
//                redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
//                long proc = System.currentTimeMillis() - start;
//                log.info(Log_name + "|PutDATAToRedis|Key|" + key + "|ExecuteTime|" + proc);
//            }
//        } else {
//            list = new Gson().fromJson(resultRedis, new TypeToken<List<Game_Html5>>() {
//            }.getType());
//            long proc = System.currentTimeMillis() - start;
//            log.info(Log_name + "|GetDATAFromRedis|Key|" + key + "|ExecuteTime|" + proc);
//        }
        for (Game_Html5 game : list) {
            String link = game.getLink();
            String banner = game.getBanner();
            String icon = game.getIcon();
            String font = game.getFont();
            // set domain
            game.setLink(appConfig.getDomain_game_html5() + link);
            game.setBanner(appConfig.getDomain_game_html5_media() + banner);
            game.setIcon(appConfig.getDomain_game_html5_media() + icon);
            game.setFont(appConfig.getDomain_game_html5_media() + font);
        }
        return list;
    }

    public List<Game_Html5> getListGameApp() {
        List<Game_Html5> list = dao.getListGameApp();

//        String LOG_PFIX_METHOD = "getListGameHtml5";
//        String key = Game_IKey.GameApp;
//        String resultRedis = "";
//        long start = System.currentTimeMillis();
//        try { // get data from redis
//            resultRedis = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
//        } catch (Exception ex) {
//            log.error(LOG_PFIX_METHOD + "|ERROR", ex.getMessage(), ex);
//            resultRedis = "";
//        }
//        if (StringUtils.isEmpty(resultRedis)) { // check data from redis // if null
//            list = dao.getListGameApp();
//            if (list.size() > 0) {
//                redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(list));
//                redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
//                long proc = System.currentTimeMillis() - start;
//                log.info(LOG_PFIX_METHOD + "|PutDATAToRedis|Key|" + key + "|ExecuteTime|" + proc);
//            }
//        } else {
//            list = new Gson().fromJson(resultRedis, new TypeToken<List<Game_Html5>>() {
//            }.getType());
//            long proc = System.currentTimeMillis() - start;
//            log.info(LOG_PFIX_METHOD + "|GetDATAFromRedis|Key|" + key + "|ExecuteTime|" + proc);
//        }
        for (Game_Html5 game : list) {
            String link = game.getLink();
            String banner = game.getBanner();
            String icon = game.getIcon();
            String font = game.getFont();
            // set domain
            game.setLink(appConfig.getDomain_game_html5() + link);
            game.setBanner(appConfig.getDomain_game_html5_media() + banner);
            game.setIcon(appConfig.getDomain_game_html5_media() + icon);
            game.setFont(appConfig.getDomain_game_html5_media() + font);
        }
        return list;
    }

    public Map<String, Object> getListGameAppV2(Integer page, Integer size) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Game_Html5> list = dao.getListGameAppV2(page, size);
            List<Object> layoutGames = new ArrayList<>();

            List<LayoutMiniApp> layoutMiniAppsAddition = miniAppDao.getMiniAppsAddition(Arrays.asList("2"), Arrays.asList(10012L, 10015L));
            layoutGames.addAll(layoutMiniAppsAddition);
            for (Game_Html5 game : list) {
                layoutGames.add(LayoutGame.builder()
                        .id(game.getId())
                        .title(game.getName())
                        .image(appConfig.getDomain_game_html5_media() + game.getIcon())
                        .deeplink("https://my.lumitel.bi?m=game&ref=" + game.getId())
                        .build());
            }

            result.put("code", 200);
            result.put("message", "success");
            result.put("data", layoutGames);
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage(), e);
            result.put("code", 500);
            result.put("message", "Error in server");
        }
        return result;
    }

    public List<Game_Category> getListCategory() {
        List<Game_Category> list = dao.getListCategory();
//        String LOG_PFIX_METHOD = "getListCategory";
//        String key = Game_IKey.Category;
//        String resultRedis = "";
//        long start = System.currentTimeMillis();
//        try { // get data from redis
//            resultRedis = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
//        } catch (Exception ex) {
//            log.error(LOG_PFIX_METHOD + "|ERROR", ex.getMessage(), ex);
//            resultRedis = "";
//        }
//        if (StringUtils.isEmpty(resultRedis)) { // check data from redis // if null
//            list = dao.getListCategory();
//            if (list.size() > 0) {
//                redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(list));
//                redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
//                long proc = System.currentTimeMillis() - start;
//                log.info(LOG_PFIX_METHOD + "|PutDATAToRedis|Key|" + key + "|ExecuteTime|" + proc);
//            }
//        } else {
//            list = new Gson().fromJson(resultRedis, new TypeToken<List<Game_Category>>() {
//            }.getType());
//            long proc = System.currentTimeMillis() - start;
//            log.info(LOG_PFIX_METHOD + "|GetDATAFromRedis|Key|" + key + "|ExecuteTime|" + proc);
//        }
        for (Game_Category category : list) {
            String icon = category.getIcon();
            category.setIcon(appConfig.getDomain_game_html5_media() + icon);
        }
        return list;
    }

    public Game_Html5 getGame(int game_id) {
//        String redisResult = "";
//        String key = "GameHtml5:" + game_id;
        Game_Html5 game = dao.getGame(game_id);
//        long start = System.currentTimeMillis();
//        try {
//            redisResult = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
//        } catch (Exception e) {
//            log.error("getGame|Exception|" + e.getMessage(), e);
//            redisResult = "";
//        }
//        if (StringUtils.isEmpty(redisResult)) {
//            game = dao.getGame(game_id);
//            redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(game));
//            redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
//            long proc = System.currentTimeMillis() - start;
//            log.info("getGame|PutDATAToRedis|Key|" + key + "|ExecuteTime|" + proc);
//        } else {
//            game = new Gson().fromJson(redisResult, Game_Html5.class);
//            long proc = System.currentTimeMillis() - start;
//            log.info("getGame|GetDATAFromRedis|Key|" + key + "|ExecuteTime|" + proc);
//        }
        return game;
    }

    public Game_Highscore getGameHighScore(String username, int game_id) {
        Game_Highscore game_highscore = new Game_Highscore();
        String gameScore = IKey.GameScore;
        String LOG_PFIX_METHOD = "getGameHighScore";
        String resultRedis = "";
        String key = String.format(gameScore, username, game_id);
        long start = System.currentTimeMillis();
        try { // get data from redis
            resultRedis = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
        } catch (Exception ex) {
            log.error(LOG_PFIX_METHOD + "|ERROR", ex.getMessage(), ex);
            resultRedis = "";
        }
        if (StringUtils.isEmpty(resultRedis)) { // check data from redis // if null
            game_highscore = dao.getGameHighScore(username, game_id);
            if (game_highscore == null) {
                game_highscore = new Game_Highscore();
                String id = String.valueOf(game_id) + username;
                game_highscore.setId(id);
                game_highscore.setHighscore(0);
                game_highscore.setGameId(game_id);
                game_highscore.setUsername(username);
                dao.saveGameHighScore(game_highscore);
            }
            redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(game_highscore));
            redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
            long proc = System.currentTimeMillis() - start;
            log.info("getGameHighScore|PutDataToRedis|Key|" + key + "|ExecuteTime|" + proc);
        } else {
            game_highscore = new Gson().fromJson(resultRedis, Game_Highscore.class);
            long proc = System.currentTimeMillis() - start;
            log.info("getGameHighScore|GetDATAFromRedis|Key|" + key + "|ExecuteTime|" + proc);
        }
        return game_highscore;
    }

//    public List<Map<String, Object>> getMostPlayingGame(int page, int size) {
//        try {
//            String key = "getMostPlayingGame:" + page + ":" + size;
//
//        } catch (Exception e) {
//            log.error("getMostPlayingGame|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
//        }
//        return new ArrayList<>();
//    }

    public void deleteGameLog(String msisdn) {
        try {
            long start = System.currentTimeMillis();
            int game_log = dao.deleteGameLog(msisdn);
            long proc_log = System.currentTimeMillis() - start;
            log.info("deleteGameLog|Msisdn|" + msisdn + "|log|" + game_log + "|ExecuteTime|" + proc_log);
            // highscore
            int game_highscore = dao.deleteHighscore(msisdn);
            long proc_hc = System.currentTimeMillis() - proc_log;
            log.info("deleteGameLog|Msisdn|" + msisdn + "|highscore|" + game_highscore + "|ExecuteTime|" + proc_hc);
            // dashboard
            int game_dashboard = dao.deleteDashboard(msisdn);
            long proc_db = System.currentTimeMillis() - proc_hc;
            log.info("deleteGameLog|Msisdn|" + msisdn + "|highscore|" + game_highscore + "|ExecuteTime|" + proc_db);
        } catch (Exception e) {
            log.error("deleteGameLog|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'searchGame:' + #key+':'+#page+':'+#size")
    public List<com.ringme.superapp.api.dao.solr.entity.Game_Html5> searchGame(String key, int page, int size) {
        try {
            Page<com.ringme.superapp.api.dao.solr.entity.Game_Html5> games = gameRepository.getGameLike(key, PageRequest.of(page, size));
            List<com.ringme.superapp.api.dao.solr.entity.Game_Html5> list = games.getContent();
            return list;
        } catch (Exception e) {
            log.error("searchGame|Key|" + key + "|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }
}
