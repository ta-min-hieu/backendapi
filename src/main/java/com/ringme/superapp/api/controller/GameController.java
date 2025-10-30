package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.config.IKey;
import com.ringme.superapp.api.dao.mongo.entity.GameRewardConfig;
import com.ringme.superapp.api.dao.mysql.GameDao;
import com.ringme.superapp.api.dao.mysql.entity.*;
import com.ringme.superapp.api.dto.layout.LayoutRanking;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.feature.gameprize.dao.GamePrizeDao;
import com.ringme.superapp.api.feature.gameprize.service.GamePrizeService;
import com.ringme.superapp.api.feature.luckywheel.service.TurnsManager;
import com.ringme.superapp.api.feature.luckywheel.service.UserMissionService;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.GameHtmlService;

import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.XXTea;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.concurrent.TimeUnit;

@RequestMapping("/gamehtml5")
@RestController
public class GameController {
    private static final Logger logger = LogManager.getLogger(GameController.class);
    private static final Logger gameLog = LogManager.getLogger("playGameLog");
    @Autowired
    @Qualifier("redisTemplate")
    private RedisTemplate<String, Object> redisService;

    @Autowired
    private AuthenticationService authService;

    @Lazy
    @Autowired
    private TurnsManager turnsManager;

    private String secKey = "fPY9TAz4Lt";

    @Autowired
    private GameDao dao;
    //private String result = "";
    @Autowired
    private GameHtmlService gameHtmlService;
    @Autowired
    private GamePrizeService gamePrizeService;
    private JsonObject obj = new JsonObject();
    private Map<Integer, Integer> game = new HashMap<>();
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private GamePrizeDao gamePrizeDao;

    @Autowired
    UserMissionService userMissionService;

    //    @RequestMapping(value = "/log", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @GetMapping("/log")
    @ResponseBody
    public ResponseEntity<?> getLogger(
            @RequestParam(value = "msisdn", required = true) String msisdn,
            @RequestParam(value = "error", required = true) String error,
            @RequestParam(value = "errorCode", required = false) String errorCode
    ) {
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        JsonObject detail = new JsonObject();
        detail.addProperty("msisdn", msisdn);
        detail.addProperty("error", error);
        detail.addProperty("errorCode", errorCode);
        logger.info("Detail|" + detail.toString());
        jsonObject.addProperty("status", 200);
        jsonObject.addProperty("message", "OK");
        JsonElement element = new Gson().fromJson(detail, JsonElement.class);
        jsonObject.add("data", element);
        logger.info("Json|" + jsonObject.toString());
        long proc = System.currentTimeMillis() - start;
        logger.info("logger|Msisdn|" + msisdn + "|Error|" + error + "|ErrorCode|" + errorCode + "|ExecuteTime|" + proc);
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/checkUserGame", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public int checkUserGame(
            @RequestBody CheckUser checkUser,
            HttpServletRequest request
    ) {
        long start = System.currentTimeMillis();
        try {
            String msisdn = authService.getUserNameFromHttpRequest(request);

            int numberGame = dao.getUserGame(msisdn, checkUser.getStartDate(), checkUser.getEndDate());
            long proc = System.currentTimeMillis() - start;
            logger.info("checkUserGame|Msisdn" + checkUser.getMsisdn() + "|GameCount|" + numberGame + "|ExecuteTime|" + proc);
            return numberGame;
        } catch (Exception e) {
            logger.error("checkUserGame|Exception|" + e.getMessage(), e);
            return 0;
        }

    }


    @SneakyThrows
    @RequestMapping(value = "/getListGameCategory", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getListGameCategory(
            @RequestParam("msisdn") String msisdn,
            @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
            @RequestParam(required = true, value = "timestamp") Long timestamp,
            @RequestParam(required = false, value = "security") String security,
            @RequestParam(required = false, value = "clientType") String clientType,
            @RequestParam(required = false, value = "revision") String revision,
            HttpServletRequest request
    ) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        List<Game_By_Category> list = new ArrayList<>();

        // check authen
        msisdn = authService.getUserNameFromHttpRequest(request);
        long start = System.currentTimeMillis();
        list = gameHtmlService.getListGame_Category();
        Set<String> category = new LinkedHashSet<>();
        for (Game_By_Category games : list) {
            category.add(games.getCategory().getName());
        }
        //
        // JsonObject jsonObject1 = new JsonObject();
//            Set<JsonObject> set = new TreeSet<>();
        JsonArray jsonElements = new JsonArray();
        int i = 1;
        for (String s : category) {
            List<Game_Html5> list1 = new ArrayList<>();
            for (Game_By_Category games : list) {
                if (games.getCategory().getName().equals(s)) {
                    list1.add(games.getGameHtml5());
                }
            }
            JsonElement element = new Gson().toJsonTree(list1, new TypeToken<List<Game_By_Category>>() {
            }.getType());

            JsonObject jsonObject2 = new JsonObject();
            jsonObject2.addProperty("Category", s);
            jsonObject2.addProperty("viewType", i++);
            jsonObject2.add("GameList", element);
            jsonElements.add(jsonObject2);
        }
        jsonObject.addProperty("code", 200);
        jsonObject.addProperty("message", "success");
//            JsonElement element = new Gson().toJsonTree(set, new TypeToken<List<Game_By_Category>>() {
//            }.getType());
        jsonObject.add("data", jsonElements);
        long proc = System.currentTimeMillis() - start;
        logger.info("getListGameCategory|Msisdn|" + msisdn + "|SUCCESS|ExecuteTime|" + proc);

        result = jsonObject.toString();
        return ResponseEntity.ok(jsonObject);
    }

//    @RequestMapping(value = "/getListGameCategoryTest", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
//    @ResponseBody
//    public ResponseEntity<?> getListGameCategoryTest(
//            @RequestParam("msisdn") String msisdn,
//            @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
//            @RequestParam(required = true, value = "timestamp") Long timestamp,
//            @RequestParam(required = false, value = "security") String security,
//            @RequestParam(required = false, value = "clientType") String clientType,
//            @RequestParam(required = false, value = "revision") String revision,
//            HttpServletRequest request
//    ) {
//        String result = "";
//        JsonObject jsonObject = new JsonObject();
//        List<Game_By_Category> list = new ArrayList<>();
//
//        try {
//            long start = System.currentTimeMillis();
//
//            list = gameHtmlService.getListGame_Category();
//
//            Set<String> category = new LinkedHashSet<>();
//            for (Game_By_Category games : list) {
//                category.add(games.getCategory().getName());
//            }
//            JsonArray jsonElements = new JsonArray();
//            int i = 1;
//            for (String s : category) {
//                List<Game_Html5> list1 = new ArrayList<>();
//                for (Game_By_Category games : list) {
//                    if (games.getCategory().getName().equals(s)) {
//                        list1.add(games.getGameHtml5());
//                    }
//                }
//                JsonElement element = new Gson().toJsonTree(list1, new TypeToken<List<Game_By_Category>>() {
//                }.getType());
//
//                JsonObject jsonObject2 = new JsonObject();
//                jsonObject2.addProperty("Category", s);
//                jsonObject2.addProperty("viewType", i++);
//                jsonObject2.add("GameList", element);
//                jsonElements.add(jsonObject2);
//            }
//
//            jsonObject.addProperty("code", 200);
//            jsonObject.addProperty("message", "success");
////            JsonElement element = new Gson().toJsonTree(jsonElements, new TypeToken<List<Game_By_Category>>() {
////            }.getType());
//            jsonObject.add("data", jsonElements);
//            long proc = System.currentTimeMillis() - start;
//            logger.info("getListGameCategory|Msisdn|" + msisdn + "|SUCCESS|ExecuteTime|" + proc);
//        } catch (Exception e) {
//            logger.error("getListGameCategory|Exception|" + e.getMessage(), e);
//            jsonObject.addProperty("code", 400);
//            jsonObject.addProperty("message", "server error");
//            jsonObject.add("data", null);
//        }
//        return ResponseEntity.ok(jsonObject);
//    }


    @RequestMapping(value = "/playGame", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> playGame(
            @RequestParam("msisdn") String msisdn,
            @RequestParam(value = "gameId") int gameId,
            @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
            @RequestParam(required = true, value = "timestamp") Long timestamp,
            @RequestParam(required = false, value = "security") String security,
            @RequestParam(required = false, value = "clientType") String clientType,
            @RequestParam(required = false, value = "revision") String revision,
            HttpServletRequest request) throws ReengNotAuthorizedException, UnsupportedEncodingException {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        logger.info("playGame|Msisdn|" + msisdn + "|GameId|" + gameId + "|Time|" + timestamp + "|START");

        // check authen
        authService.checkAuthorizationV2("playGame", request, timestamp, security, msisdn);
        msisdn = authService.getUserNameFromHttpRequest(request);
        //logger.info("playGame|Check Authen|Success");
        //getLink
        String clientIP = getClientIpAddress(request);
        logger.info("playGame|msisdn|" + msisdn + "|ClientIP|" + clientIP);
        Game_Html5 game = gameHtmlService.getGame(gameId);
        if (game != null) {
            String link = game.getLink();
            //TODO: token = SHA(msisdn + "|" + clientIP + "|" + gameID + "|" + timestamp)
            String data2encrypt = msisdn + "|" + clientIP + "|" + gameId + "|" + timestamp;
            String token = XXTea.encryptToBase64String(data2encrypt, secKey);
            game.setLink(appConfig.getDomain_game_html5() + link + "?token=" + URLEncoder.encode(token, "UTF-8") + "&game_id=" + gameId);
            game.setIcon(appConfig.getDomain_game_html5_media() + game.getIcon());
            game.setFont(appConfig.getDomain_game_html5_media() + game.getFont());
            game.setBanner(appConfig.getDomain_game_html5_media() + game.getBanner());
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "Success");
            JsonElement element = new Gson().toJsonTree(game);
            jsonObject.add("data", element);
            long proc = System.currentTimeMillis() - start;
            logger.info("playGame|Msisdn|" + msisdn + "|GetLinkSuccess|" + "|" + gameId + "|ExecuteTime|" + proc);
            // write log action
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String logInfo = time + "|" + msisdn + "|GAME|" + gameId;
            gameLog.info(logInfo);
        } else {
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "Success");
            jsonObject.addProperty("data", "Null");
        }

        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/playGameTest", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> playGameTest(
            @RequestParam("msisdn") String msisdn,
            @RequestParam(value = "gameId") int gameId,
            @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
            @RequestParam(required = true, value = "timestamp") Long timestamp,
            @RequestParam(required = false, value = "security") String security,
            @RequestParam(required = false, value = "clientType") String clientType,
            @RequestParam(required = false, value = "revision") String revision,
            HttpServletRequest request) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            String clientIP = getClientIpAddress(request);
            logger.info("playGameTest|msisdn|" + msisdn + "|ClientIP|" + clientIP);
            Game_Html5 game = gameHtmlService.getGame(gameId);
            if (game != null) {
                String link = game.getLink();
                //TODO: token = SHA(msisdn + "|" + clientIP + "|" + gameID + "|" + timestamp)
                String data2encrypt = msisdn + "|" + clientIP + "|" + gameId + "|" + timestamp;
                String token = XXTea.encryptToBase64String(data2encrypt, secKey);
                game.setLink(appConfig.getDomain_game_html5() + link + "?token=" + URLEncoder.encode(token, "UTF-8") + "&game_id=" + gameId);
                game.setIcon(appConfig.getDomain_game_html5_media() + game.getIcon());
                game.setFont(appConfig.getDomain_game_html5_media() + game.getFont());
                game.setBanner(appConfig.getDomain_game_html5_media() + game.getBanner());
                long proc = System.currentTimeMillis() - start;
                logger.info("playGame|Msisdn|" + msisdn + "|GetLinkSuccess|" + "|" + gameId + "|ExecuteTime|" + proc);
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", "Success");
                JsonElement element = new Gson().toJsonTree(game);
                jsonObject.add("data", element);
            } else {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", "Success");
                jsonObject.addProperty("data", "Null");
            }
        } catch (Exception e) {
            logger.error("playGame|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "server error");
            jsonObject.add("data", null);
        }
        result = jsonObject.toString();
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/getListCategory", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getListCategory(@RequestParam("msisdn") String msisdn,
                                             @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
                                             @RequestParam(required = true, value = "timestamp") Long timestamp,
                                             @RequestParam(required = false, value = "security") String security,
                                             @RequestParam(required = false, value = "clientType") String clientType,
                                             @RequestParam(required = false, value = "revision") String revision,
                                             HttpServletRequest request) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        // check authen
        List<Game_Category> list = gameHtmlService.getListCategory();
        jsonObject.addProperty("code", 200);
        jsonObject.addProperty("message", "success");
        JsonElement element = new Gson().toJsonTree(list, new TypeToken<List<Game_Category>>() {
        }.getType());
        jsonObject.add("data", element);
        long proc = System.currentTimeMillis() - start;
        logger.info("getListCategory|Msisdn|" + msisdn + "|SUCCESS|ExecuteTime|" + proc);

        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/getListCategoryTest", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getListCategoryTest(@RequestParam("msisdn") String msisdn,
                                                 @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
                                                 @RequestParam(required = true, value = "timestamp") Long timestamp,
                                                 @RequestParam(required = false, value = "security") String security,
                                                 @RequestParam(required = false, value = "clientType") String clientType,
                                                 @RequestParam(required = false, value = "revision") String revision,
                                                 HttpServletRequest request) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            List<Game_Category> list = gameHtmlService.getListCategory();
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            JsonElement element = new Gson().toJsonTree(list, new TypeToken<List<Game_Category>>() {
            }.getType());
            jsonObject.add("data", element);
            long proc = System.currentTimeMillis() - start;
            logger.info("getListCategory|Msisdn|" + msisdn + "|SUCCESS|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getListCategory|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
        }
        result = jsonObject.toString();
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/getListGameByCategory", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getListGameByCategory(@RequestParam("msisdn") String msisdn,
                                                   @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
                                                   @RequestParam(value = "offset") int offset,
                                                   @RequestParam(value = "limit") int limit,
                                                   @RequestParam(value = "category") String category,
                                                   @RequestParam(required = true, value = "timestamp") Long timestamp,
                                                   @RequestParam(required = false, value = "security") String security,
                                                   @RequestParam(required = false, value = "clientType") String clientType,
                                                   @RequestParam(required = false, value = "revision") String revision,
                                                   HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();

        List<Game_Html5> list = gameHtmlService.getListGameByCategory(offset, limit, category);
        String clientIP = getClientIpAddress(request);
        jsonObject.addProperty("code", 200);
        jsonObject.addProperty("message", "success");
        JsonElement element = new Gson().toJsonTree(list, new TypeToken<List<Game_Html5>>() {
        }.getType());
        jsonObject.add("data", element);
        long proc = System.currentTimeMillis() - start;
        logger.info("getListGameByCategory|Msisdn|" + msisdn + "|SUCCESS|ExecuteTime|" + proc);

        return ResponseEntity.ok(jsonObject);
    }

//    @RequestMapping(value = "/getListGameByCategoryTest", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
//    @ResponseBody
//    public ResponseEntity<?> getListGameByCategoryTest(@RequestParam("msisdn") String msisdn,
//                                                       @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
//                                                       @RequestParam(value = "offset") int offset,
//                                                       @RequestParam(value = "limit") int limit,
//                                                       @RequestParam(value = "category") String category,
//                                                       @RequestParam(required = true, value = "timestamp") Long timestamp,
//                                                       @RequestParam(required = false, value = "security") String security,
//                                                       @RequestParam(required = false, value = "clientType") String clientType,
//                                                       @RequestParam(required = false, value = "revision") String revision,
//                                                       HttpServletRequest request) {
//        String result = "";
//        JsonObject jsonObject = new JsonObject();
//        long start = System.currentTimeMillis();
//        try {
//            List<Game_Html5> list = gameHtmlService.getListGameByCategory(offset, limit, category);
//            String clientIP = getClientIpAddress(request);
//            jsonObject.addProperty("code", 200);
//            jsonObject.addProperty("message", "success");
//            JsonElement element = new Gson().toJsonTree(list, new TypeToken<List<Game_Html5>>() {
//            }.getType());
//            jsonObject.add("data", element);
//            long proc = System.currentTimeMillis() - start;
//            logger.info("getListGameByCategory|Msisdn|" + msisdn + "|SUCCESS|ExecuteTime|" + proc);
//        } catch (Exception e) {
//            logger.error("getListGameByCategory|Exception|" + e.getMessage(), e);
//            jsonObject.addProperty("code", 400);
//            jsonObject.addProperty("desc", "server error");
//            jsonObject.add("data", null);
//        }
//        result = jsonObject.toString();
//        return ResponseEntity.ok(jsonObject);
//    }

    @RequestMapping(value = "/getListGameApp-v2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getListGameAppV2(@RequestHeader("revision") String revision,
                                              @RequestHeader("clientType") String clientType,
                                              @RequestHeader("Accept-language") String lang,
                                              @RequestHeader("msisdn") String msisdn,
                                              @RequestParam("page") Integer page,
                                              @RequestParam("size") Integer size) {
        try {
            logger.info("revision: {} | clientType: {} | Accept-language: {} | msisdn: {} | page: {} | size: {}", revision, clientType, lang, msisdn, page, size);
            Map<String, Object> result = gameHtmlService.getListGameAppV2(page, size);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Exception: {}", e.getMessage(), e);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getMessageJsonObj());
        }
    }

    @RequestMapping(value = "/getListGameApp", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getListGameApp(@RequestParam("msisdn") String msisdn,
                                            @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
                                            @RequestParam(required = true, value = "timestamp") Long timestamp,
                                            @RequestParam(required = false, value = "security") String security,
                                            @RequestParam(required = false, value = "clientType") String clientType,
                                            @RequestParam(required = false, value = "revision") String revision,
                                            HttpServletRequest request) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        // check authen

        List<Game_Html5> list = gameHtmlService.getListGameApp();
        String clientIP = getClientIpAddress(request);

        jsonObject.addProperty("code", 200);
        jsonObject.addProperty("message", "success");
        JsonElement element = new Gson().toJsonTree(list, new TypeToken<List<Game_Html5>>() {
        }.getType());
        jsonObject.add("data", element);
        long proc = System.currentTimeMillis() - start;
        logger.info("getListGameApp|Msisdn|" + msisdn + "|SUCCESS|ExecuteTime|" + proc);
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/getListGameAppTest", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getListGameAppTest(@RequestParam("msisdn") String msisdn,
                                                @RequestParam(required = true, value = "language", defaultValue = "rn") String language,
                                                @RequestParam(required = true, value = "timestamp") Long timestamp,
                                                @RequestParam(required = false, value = "security") String security,
                                                @RequestParam(required = false, value = "clientType") String clientType,
                                                @RequestParam(required = false, value = "revision") String revision,
                                                HttpServletRequest request) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            // check authen
            //if (StringUtils.isNotEmpty(security)) {
            //authService.checkAuthenV2("getListGameApp", secApi, timestamp, security, msisdn);
            //}
            List<Game_Html5> list = gameHtmlService.getListGameApp();
            String clientIP = getClientIpAddress(request);

            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            JsonElement element = new Gson().toJsonTree(list, new TypeToken<List<Game_Html5>>() {
            }.getType());
            jsonObject.add("data", element);
            long proc = System.currentTimeMillis() - start;
            logger.info("getListGameApp|Msisdn|" + msisdn + "|SUCCESS|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getListGameApp|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
        }
        result = jsonObject.toString();
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/getscore", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getScore(@RequestParam("game_id") int gameId,
                                      @RequestParam("token") String token,
                                      HttpServletRequest request) {
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        Game_GetScore game_score = new Game_GetScore();
        try {

            String decryptedToken = XXTea.decryptBase64StringToString(token, secKey);
            String[] values = decryptedToken.split("\\|");

            String usernameByToken = values[0];
            String ClientIPByToken = values[1];

            int gameIdByToken = Integer.parseInt(values[2]);
            long timestampByToken = Long.parseLong(values[3]);
            String clientIP = getClientIpAddress(request);
            //TODO compare IP, check now - timestamp < 1h
            //TODO: token = SHA(msisdn + "|" + clientIP + "|" + gameID + "|" + timestamp)
            boolean checkGameId = gameId == gameIdByToken; // check game id
            if (!checkGameId) {
                logger.error("getScore|Username|" + usernameByToken + "|GameId|" + gameId + "|GameId By Token|" + gameIdByToken);
            }
            long timestampSub = start - timestampByToken; // timestamp sub
            boolean checkTimestamp = (timestampSub < 3600000); // 1 hour
            if (!checkTimestamp) {
                logger.error("getScore|Username|" + usernameByToken + "|Start|" + start + "|timestampByToken|" + timestampByToken);
            }
            boolean checkToken = checkTimestamp && checkGameId;

            // TODO get score
            //Game_Highscore game_highscore = dao.getGameHighScore(usernameByToken, gameIdByToken);
            Game_Highscore game_highscore = gameHtmlService.getGameHighScore(usernameByToken, gameId);
            //logger.info("getScore|HighScore|DATA : " + new Gson().toJson(game_highscore));
            if (checkToken) {
                jsonObject.addProperty("status", 200);
                jsonObject.addProperty("score", game_highscore.getHighscore());
                long proc = System.currentTimeMillis() - start;
                logger.info("getScore|SUCCESS|" + usernameByToken + "|" + gameId + "|" +
                        game_highscore.getHighscore() + "|ExecuteTime|" + proc);
                game_score.setScore(game_highscore.getHighscore());
                game_score.setUser_id(usernameByToken);
                game_score.setGame_id(gameId);
                dao.saveGameGetScore(game_score);
            } else {
                long proc = System.currentTimeMillis() - start;
                jsonObject.addProperty("status", 404);
                logger.info("getScore|FAILED|CheckTokenFail" + "|" + gameId + "|ExecuteTime|" + proc);
            }

        } catch (Exception e) {
            logger.error("getScore|FAILED|" + "|" + gameId + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("status", 404);
        }
        return ResponseEntity.ok(jsonObject);
    }


    @RequestMapping(value = "/submitscore", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> submitScore(@RequestParam("game_id") int gameId,
                                         @RequestParam("score") int score,
                                         @RequestParam("token") String token,
                                         HttpServletRequest request) {
        String result = "";
        Date datetime = Calendar.getInstance().getTime();
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        Game_Highscore game_highscore = new Game_Highscore();
        String usernameByToken = "";
        try {

            String decryptedToken = XXTea.decryptBase64StringToString(token, secKey);
            String[] values = decryptedToken.split("\\|");
            usernameByToken = values[0];
            String ClientIPByToken = values[1];
            int gameIdByToken = Integer.parseInt(values[2]);
            long timestampByToken = Long.parseLong(values[3]);
            if ("0349006629|+67075600203".contains(usernameByToken)) {
                logger.info("submitscore|Msisdn|" + usernameByToken);
            }
            turnsManager.addTurnForPlayGame(usernameByToken, gameIdByToken);

            String clientIP = getClientIpAddress(request);
            //TODO compare IP, check now - timestamp < 1h
            //TODO: token = SHA(msisdn + "|" + clientIP + "|" + gameID + "|" + timestamp)
            boolean checkGameId = gameId == gameIdByToken; // check game id
//            boolean checkClientIP = clientIP.equals(ClientIPByToken); // compare IP
            long timestampSub = start - timestampByToken; // timestamp sub
            boolean checkTimestamp = (timestampSub < 3600000); // 1 hour
            boolean checkToken = checkTimestamp && checkGameId;
            // Save game log
            if (checkToken) {
                //logger.info("Submit Score|CheckToken|Success|" + usernameByToken + "|" + gameIdByToken + "|" + checkTimestamp);
                GameLog gameLog = new GameLog();
                //gameLog.setId(String.valueOf(gameId) + usernameByToken);
                gameLog.setGameId(gameId);
                gameLog.setUserId(usernameByToken);
                gameLog.setScore(score);
                gameLog.setTime(datetime);
                int i = dao.saveGameLog(gameLog);
                //logger.info("submitScore|GAMELOG|DATA :" + new Gson().toJson(gameLog));
                //game_highscore = dao.getGameHighScore(usernameByToken, gameId);
                game_highscore = gameHtmlService.getGameHighScore(usernameByToken, gameId);
                //logger.info("SubmitScore|GetHighScore|" + game_highscore.getId() + "|" + game_highscore.getUsername() + "|" + game_highscore.getGameId() + "|" + game_highscore.getHighscore());
                // cập nhật điểm cao
                if (score > game_highscore.getHighscore()) {
                    game_highscore.setHighscore(score);

                    String key = String.format(IKey.GameScore, game_highscore.getUsername(), game_highscore.getGameId());
                    redisService.opsForHash().put(key, "data", new Gson().toJson(game_highscore));
                    redisService.expire(key, 1, TimeUnit.DAYS);
                    int j = dao.updateGameHighScore(game_highscore);
                    long proc = System.currentTimeMillis() - start;
                    jsonObject.addProperty("status", 200);
                    logger.info("submitScore|UPDATE|Msisdn|" + usernameByToken + "|" + gameId + "|" + game_highscore.getHighscore() + "|SUCCESS|ExecuteTime|" + proc);
                } else {
                    jsonObject.addProperty("status", 200);
                    long proc = System.currentTimeMillis() - start;
                    logger.info("submitScore|LOG|Msisdn|" + usernameByToken + "|" + gameId + "|" + game_highscore.getHighscore() + "|SUCCESS|ExecuteTime|" + proc);
                }

                // add daily score
                boolean is_enable = gamePrizeService.getEnableStatus();
                if (is_enable) {
                    logger.info("Game Prize|Msisdn|" + usernameByToken + "|In event");
                    gamePrizeService.addDailyScore(usernameByToken, score);
                } else {
                    logger.info("Game Prize|Msisdn|" + usernameByToken + "|Not in event");
                }
            } else {
                long proc = System.currentTimeMillis() - start;
                logger.info("submitScore|UPDATE|CheckTokenFail|Msisdn|" + usernameByToken + "|" + gameId + "|" + score + "|ExecuteTime|" + proc);
                jsonObject.addProperty("status", 404);
            }
        } catch (Exception e) {
            logger.error("submitScore|Msisdn|" + usernameByToken + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("status", 404);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/clearCache", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> clearCacheGame(@RequestParam(value = "msisdn") String msisdn,
                                            @RequestParam("key") String key) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            if (StringUtils.isNotEmpty(key)) {
                redisService.delete(key);
                logger.info("clearCacheGame|Key|" + key);
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", "clear cache game success");
                long proc = System.currentTimeMillis() - start;
                logger.info("clearCacheGame|Msisdn|" + msisdn + "|Success|ExecuteTime|" + proc);
                return ResponseEntity.ok(jsonObject);
            }
            List<String> list = new ArrayList<>();
            list.add("GameHtml5");
            list.add("Game_Category");
            list.add("Game_By_Category:0:10:Hot Games");
            list.add("Game_By_Category:0:10:Top Games");
            list.add("Game_By_Category:0:10:Banner");
            list.add("Game_By_Category:0:10:Popular Games");
            for (String s : list) {
                redisService.delete(s);
                logger.info("clearCacheGame|Key|" + s);
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "clear cache game success");
            long proc = System.currentTimeMillis() - start;
            logger.info("clearCacheGame|Msisdn|" + msisdn + "|Success|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("clearCacheGame|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 404);
            jsonObject.addProperty("message", "clear cache game fail");
        }
        return ResponseEntity.ok(jsonObject);
    }


    private static final String[] HEADERS_TO_TRY = {"X-Forwarded-For",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP",
            "HTTP_X_FORWARDED_FOR",
            "HTTP_X_FORWARDED",
            "HTTP_X_CLUSTER_CLIENT_IP",
            "HTTP_CLIENT_IP",
            "HTTP_FORWARDED_FOR",
            "HTTP_FORWARDED",
            "HTTP_VIA",
            "REMOTE_ADDR"};

    private String getClientIpAddress(HttpServletRequest request) {
        for (String header : HEADERS_TO_TRY) {
            String ip = request.getHeader(header);
            if (ip != null && ip.length() != 0 && !"unknown".equalsIgnoreCase(ip)) {
                return ip;
            }
        }
        return request.getRemoteAddr();
    }

    @RequestMapping(value = "/test/writelog", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> writeLog(@RequestParam("msisdn") String msisdn,
                                      @RequestParam("gameId") String gameId) {
        try {
            // write log action
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String logInfo = time + "|" + msisdn + "|GAME|" + gameId;
            gameLog.info(logInfo);
            logger.info(logInfo);

        } catch (Exception e) {
            logger.error("writeLog|Msisdn|" + msisdn + "|GameId|" + gameId + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok("OA");
    }

    @RequestMapping(value = "/most/play", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getMostPlayingGames() {
        JsonObject result = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            result = gamePrizeService.getData();
            maskMsisdn(result);
            long proc = System.currentTimeMillis() - start;
            logger.info("getMostPlayingGames|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getMostPlayingGames|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(result);
    }

    private void maskMsisdn(JsonObject jsonObject) {
        JsonArray weekArray = jsonObject.getAsJsonArray("week");
        for (JsonElement elem : weekArray) {
            if (elem.isJsonObject()) {
                JsonObject weekItem = elem.getAsJsonObject();
                if (weekItem.has("msisdn")) {
                    String msisdn = weekItem.get("msisdn").getAsString();
                    // Thay thế số ở giữa bằng ****
                    // Ví dụ: +25768666666 -> +257*****666
                    String masked = msisdn.replaceAll("(\\+\\d{3})\\d+(\\d{3})", "$1*****$2");
                    weekItem.addProperty("msisdn", masked);
                }
            }
        }
    }

    @RequestMapping(value = "/myrank", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getMyRanking(@RequestParam("msisdn") String msisdn) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            jsonObject = gamePrizeService.getMyRanking(msisdn);


            //Hiển thị tổng số lượt quay đã được tặng khi làm nhiệm vụ trong ngày.
            Integer valueSpin = userMissionService.getValueSpinInfo(msisdn);
            jsonObject.addProperty("valueSpin", valueSpin);
        } catch (Exception e) {
            logger.error("getMyRanking|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        long proc = System.currentTimeMillis() - start;
        logger.info("getMyRanking|Msisdn|{}}|ExecuteTime|{}|{}", msisdn, proc, jsonObject);
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/myrank-v2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getMyRankingV2(@RequestHeader("revision") String revision,
                                            @RequestHeader("clientType") String clientType,
                                            @RequestHeader("Accept-language") String lang,
                                            @RequestHeader("msisdn") String msisdn,
                                            @RequestParam(value = "page", required = false) Integer page,
                                            @RequestParam(value = "size", required = false) Integer size) {
        try {
            logger.info("revision: {} | clientType: {} | Accept-language: {} | msisdn: {} | page: {} | size: {}", revision, clientType, lang, msisdn, page, size);
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "Success");

            JsonObject jsonObject = gamePrizeService.getMyRanking(msisdn);
            //Hiển thị tổng số lượt quay đã được tặng khi làm nhiệm vụ trong ngày.
            Integer valueSpin = userMissionService.getValueSpinInfo(msisdn);

            JsonObject data = jsonObject.getAsJsonObject("data");
            String scoreWeek = "0";
            String rankWeek = "0";
            if (data != null) {
                scoreWeek = data.has("score_week") && !data.get("score_week").isJsonNull()
                        ? data.get("score_week").getAsString()
                        : "0";

                rankWeek = data.has("rank_week") && !data.get("rank_week").isJsonNull()
                        ? data.get("rank_week").getAsString()
                        : "0";
            }

            List<LayoutRanking> layoutRankings = new ArrayList<>();
            layoutRankings.add(LayoutRanking.builder()
                    .title(rankWeek)
                    .deeplink(valueSpin.toString())
                    .build());
            result.put("data", layoutRankings);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error: {}", e.getMessage(), e);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getMessageJsonObj());
        }
    }

    @RequestMapping(value = "/re/count", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> reCountScore(@RequestParam("start_date") String start_date,
                                          @RequestParam("end_date") String end_date) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            gamePrizeService.reCountScore(start_date, end_date);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            long proc = System.currentTimeMillis() - start;
            logger.info("reCountScore|From|" + start_date + "|To|" + end_date + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("reCountScore|From|" + start_date + "|To|" + end_date + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/remove/log", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> removeLog(@RequestParam("date") String date) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            int remove_result = gamePrizeService.removeLog(date);
            jsonObject.addProperty("data", remove_result);
            long proc = System.currentTimeMillis() - start;
            logger.info("removeLog|Date|" + date + "|count|" + remove_result + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("removeLog|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/most/play/date", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getMostPlayingGamesByDate(@RequestParam("start_date") String start_date,
                                                       @RequestParam("end_date") String end_date) {
        String result = "";
        long start = System.currentTimeMillis();
        try {
            result = gamePrizeService.getDataByDate(start_date, end_date);
            long proc = System.currentTimeMillis() - start;
            logger.info("getMostPlayingGamesByDate|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getMostPlayingGamesByDate|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(result);
    }

    @RequestMapping(value = "/pay", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> payForTopGamer() {
        String result = "";
        long start = System.currentTimeMillis();
        try {
            logger.info("payForTopGamer|START");
            // Lấy ngày hiện tại
            LocalDate today = LocalDate.now();

            // Lấy ngày đầu tuần trước đó
            LocalDate startOfPreviousWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .minusWeeks(1);

            // Lấy ngày cuối tuần trước đó
            LocalDate endOfPreviousWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            String start_date = startOfPreviousWeek.format(formatter);
            String end_date = endOfPreviousWeek.format(formatter);

            result = gamePrizeService.payForTopGamer(start_date, end_date);
            long proc = System.currentTimeMillis() - start;
            logger.info("payForTopGamer|END|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("payForTopGamer|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(result);
    }

    @RequestMapping(value = "/get/reward", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getReward() {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {

            Map<Integer, GameRewardConfig> map = gamePrizeDao.getGameRewardConfig();
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.addProperty("data", new Gson().toJson(map));
            long proc = System.currentTimeMillis() - start;
            logger.info("payForTopGamer|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("payForTopGamer|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/send/oa/test", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> sendOATest(@RequestParam("msisdn") String msisdn,
                                        @RequestParam("content") String content) {
        try {
            gamePrizeService.sendOA(msisdn, content);
        } catch (Exception e) {
            logger.error("payTest|Msisdn|" + msisdn + "|Content|" + content + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok("OK");
    }

    @RequestMapping(value = "/pay/by/phone", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> PayRewardByPhonenumber(@RequestParam("msisdn") String msisdn,
                                                    @RequestParam("content") String content,
                                                    @RequestParam("type") String type,
                                                    @RequestParam("value") String value) {
        try {
            boolean result = gamePrizeService.rePay(msisdn, content, type, value);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.addProperty("data", result);
        } catch (Exception e) {
            logger.error("payTest|Msisdn|" + msisdn + "|Content|" + content + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok("OK");
    }

    @RequestMapping(value = "/list/gameId", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getListGameId() {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            List<Integer> list = dao.getGameId();
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.add("data", new Gson().toJsonTree(list));
            long proc = System.currentTimeMillis() - start;
            jsonObject.add("data", new Gson().toJsonTree(list));
            logger.info("getListGameId|List|" + list.size() + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getListGameId|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/save/game_stat", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> saveGameStat() {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            dao.saveGameStat();
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            long proc = System.currentTimeMillis() - start;
            logger.info("saveGameStat|List|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("saveGameStat|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
        }
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/get/game_stat", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> getGameStat(@RequestParam("game_id") String game_id,
                                         @RequestParam("date") String date) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            int count = dao.getCountGetScore(game_id, date);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("count", count);
            long proc = System.currentTimeMillis() - start;
            logger.info("saveGameStat|List|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("saveGameStat|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("count", 0);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/save/game_stat/date", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> saveGameStat(@RequestParam("from_date") String from_date,
                                          @RequestParam("to_date") String to_date) {
        JsonObject jsonObject = new JsonObject();
        long start_ = System.currentTimeMillis();
        try {
            Date date_from = new SimpleDateFormat("yyyy-MM-dd").parse(from_date);
            Date date_to = new SimpleDateFormat("yyyy-MM-dd").parse(to_date);
            Calendar start = Calendar.getInstance();
            start.setTime(date_from);
            Calendar end = Calendar.getInstance();
            end.setTime(date_to);
            for (Date date = start.getTime(); start.before(end); start.add(Calendar.DATE, 1), date = start.getTime()) {
                String date_string = new SimpleDateFormat("yyyy-MM-dd").format(date);
                dao.saveGameStat(date_string);
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            long proc = System.currentTimeMillis() - start_;
            logger.info("saveGameStat|From|" + from_date + "|To|" + to_date + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("saveGameStat|From|" + from_date + "|To|" + to_date + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/getTest")
    @ResponseBody
    public ResponseEntity<?> getTestHighScore(@RequestParam("msisdn") String msisdn,
                                              @RequestParam("gameId") int gameId) {
        Game_Highscore game_highscore = gameHtmlService.getGameHighScore(msisdn, gameId);
        return ResponseEntity.ok(game_highscore);
    }
}
