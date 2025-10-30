package com.ringme.superapp.api.controller;

import com.google.gson.*;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.LuckySpinLog;
import com.ringme.superapp.api.exception.LuckyWheelException;
import com.ringme.superapp.api.exception.RecordExistException;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.feature.luckywheel.Constant;
import com.ringme.superapp.api.feature.luckywheel.MessageService;
import com.ringme.superapp.api.feature.luckywheel.dao.LuckyWheelDao;
import com.ringme.superapp.api.feature.luckywheel.dao.SecretCell;
import com.ringme.superapp.api.feature.luckywheel.dao.model.Package;
import com.ringme.superapp.api.feature.luckywheel.dao.model.WheelCell;
import com.ringme.superapp.api.feature.luckywheel.service.*;
import com.ringme.superapp.api.feature.luckywheel.task.PushMessageAllUserTask;
import com.ringme.superapp.api.feature.luckywheel.task.RemindMessageTask;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.merchant.MerchantService;
import com.ringme.superapp.api.task.LuckyWheelScheduledTask;
import com.ringme.superapp.api.utils.ErrorUtils;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PreDestroy;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

import static com.ringme.superapp.api.utils.ReengUtils.getFormatYyyyMMddHHmmss;

@Controller
@RequestMapping("/game/luckywheel")
public class LuckyWheelController {
    private static final Logger logger = LogManager.getLogger(LuckyWheelController.class);
    private static final String LOG_PREFIX = "[LUCKYWHEEL]";
    @Autowired
    private RSAService rsaService;

    @Autowired
    private RedisService redisService;

    @Autowired
    private TurnsManager turnsManager;

    @Autowired
    private LuckyWheelService luckyWheelService;

    @Autowired
    private LuckyWheelDao luckyWheelDao;

    @Autowired
    private SynPackageService synPackageService;

    @Autowired
    private MessageService messageService;

    @Autowired
    private ConfigLoader configLoader;

    @Autowired
    private RewardManager rewardManager;

    @Autowired
    private MerchantService merchantService;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private ErrorUtils errorUtils;
    @Autowired
    AuthenticationService authService;

    @PreDestroy
    public void cleanUp() {
        LuckyWheelScheduledTask.getInstance().shutdown();
    }

    @RequestMapping(value = "/reload-config", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> reloadConfig(@RequestParam("security") String security) {

        JsonObject json = new JsonObject();
        try {
            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return ResponseEntity.ok(json);
            }

            configLoader.reloadConfig();


            json.addProperty("server", configLoader.getServer());
            json.addProperty("game_start_at", getFormatYyyyMMddHHmmss.get().format(configLoader.getGameStartAt()));
            json.addProperty("game_end_at", getFormatYyyyMMddHHmmss.get().format(configLoader.getGameEndAt()));

            json.addProperty("lott_from_date", getFormatYyyyMMddHHmmss.get().format(configLoader.getLottFromDate()));
            json.addProperty("lott_to_date", getFormatYyyyMMddHHmmss.get().format(configLoader.getLottToDate()));

            json.addProperty("running_text", configLoader.getRunningText());
            json.addProperty("lott_point_incr", configLoader.getLottPointIncr());

            JsonArray reward = new JsonArray();
            for (WheelCell cell : configLoader.getListReward()) {
                JsonObject jsonItem = new JsonObject();
                jsonItem.addProperty("id", cell.getId());
                jsonItem.addProperty("rewardKey", cell.getRewardKey());
                jsonItem.addProperty("percent", cell.getPercent());
                jsonItem.addProperty("rewardValue", cell.getRewardValue());
                jsonItem.addProperty("rewardPerDay", cell.getRewardPerDay());
                jsonItem.addProperty("priority", cell.getPriority());
                reward.add(jsonItem);
            }
            json.add("reward", reward);
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info("|ERROR_syn_package|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(json);
    }


    @RequestMapping(value = "/send-oa", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> sendOA(@RequestParam("turn") int turn,
                             @RequestParam(required = false, value = "security") String security) {

        JsonObject json = new JsonObject();
        try {
            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return ResponseEntity.ok(json);
            }

            Callable<Boolean> r = new PushMessageAllUserTask(turnsManager, turn, messageService);
            LuckyWheelScheduledTask.getInstance().luckyWheelScheduleTask(r, 1, TimeUnit.SECONDS);
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info("|ERROR|msisdn=" + e.getMessage(), e);
        }
        return ResponseEntity.ok(json);
    }


    @RequestMapping(value = "/remind-oa", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> remindOA(@RequestParam(required = false, value = "security") String security) {

        JsonObject json = new JsonObject();
        try {
            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return ResponseEntity.ok(json);
            }

            Callable<Boolean> r = new RemindMessageTask(luckyWheelDao, messageService);
            LuckyWheelScheduledTask.getInstance().luckyWheelScheduleTask(r, 1, TimeUnit.SECONDS);
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info("|ERROR|msisdn=" + e.getMessage(), e);
        }
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/test", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> test(@RequestParam("msisdn") String msisdn,
                           @RequestParam("action") String action,
                           @RequestParam(required = false, value = "security") String security) {

        JsonObject json = new JsonObject();
        try {
            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return ResponseEntity.ok(json);
            }

            if ("reset_cache".equals(action)) {
                turnsManager.resetCache(msisdn);
            }
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info("|ERROR|msisdn=" + msisdn + e.getMessage(), e);
        }
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/syn_package", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    String syn_package(@RequestParam(required = false, value = "security") String security) {

        JsonObject json = new JsonObject();
        try {
            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return json.toString();
            }

            json = synPackageService.synPackage();
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info("|ERROR_syn_package|" + e.getMessage(), e);
        }
        return json.toString();
    }

    @RequestMapping(value = "/sumup-report", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> sumupReport(@RequestParam("reportDate") String reportDate,
                                  @RequestParam(required = false, value = "security") String security) {

        JsonObject json = new JsonObject();
        try {
            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return ResponseEntity.ok(json);
            }

            synPackageService.sumLuckyWheelReport(reportDate);

        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info("|ERROR_syn_package|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/log", method = RequestMethod.POST, produces = MediaType.TEXT_HTML_VALUE, consumes = MediaType.TEXT_HTML_VALUE)
    public @ResponseBody
    ResponseEntity<?> pushLog(HttpServletRequest request,
                              @RequestParam("clientType") String clientType,
                              HttpEntity<String> httpEntity) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info("LuckyWheel|PushLog|START|msisdn={}, {}", msisdn, clientType);
        JsonObject json = new JsonObject();
        try {
            String jsonReq = httpEntity.getBody();
            logger.info("LuckyWheel|PushLog|msisdn={}; {}; {}", msisdn, clientType, jsonReq);
        } catch (Exception e) {
            logger.error("LuckyWheel|PushLog|START|msisdn=" + msisdn, e);
        }

        json.addProperty("code", 200);
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/{secInfo}/inv", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    void getLottPoint(@PathVariable(value = "secInfo") Long secInfo,
                      @RequestHeader(value = "User-Agent") String userAgent,
                      HttpServletResponse httpServletResponse) {

        String logPrefix = LOG_PREFIX + "|INVITE";
        logger.info(logPrefix + "|START|secInfo=" + secInfo + "|userAgent=" + userAgent);
        try {
            userAgent = userAgent.toLowerCase();
            if (userAgent.contains("whatsapp") || userAgent.contains("facebook")) {
                logger.info(logPrefix + "|START|secInfo=" + secInfo + "|userAgent=" + userAgent + "|BOT");
            } else {
//                luckyWheelService.auditInviteMission(secInfo);
                luckyWheelService.topupInviteMission(secInfo);
            }


        } catch (Exception e) {
            logger.info(logPrefix + "|ERROR|secInfo=" + secInfo + e.getMessage(), e);
        }

        httpServletResponse.setHeader("Location", "http://kakoak.tls.tl/luckywheel/");
        httpServletResponse.setStatus(302);
    }

    @RequestMapping(value = "/spin", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> startSpin(HttpServletRequest request,
                                @RequestParam("clientType") String clientType,
                                @RequestParam("revision") String revision,
                                @RequestParam("timestamp") long timestamp,
                                @RequestParam(required = false, value = "security") String security,
                                @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                @RequestHeader("auth-api-key") String authApiKey) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        long start = System.currentTimeMillis();
        String logPrefix = LOG_PREFIX + "|SPIN";
        logger.info(logPrefix + "|msisdn=" + msisdn + "|timestamp=" + timestamp + "|security=" + security);

        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
        try {
            if (StringUtils.isNotEmpty(security)) {
//                checkAuthen(timestamp, security, msisdn, clientType, revision);
                // clientType + revision + token + timestamp
            }
            WheelCell wheelCell = luckyWheelService.spin(msisdn, lang);

            rsJson.add("data", jsonResult(wheelCell, lang));

            rsJson.addProperty("lottpoint", luckyWheelService.getLottPoint());
            rsJson.addProperty("turnRemain", luckyWheelService.getTurnRemain(msisdn));
            rsJson.addProperty("runningText", luckyWheelService.getRunningText());

        } catch (LuckyWheelException e) {
            logger.error(logPrefix + "|ERROR|msisdn=" + msisdn + "|" + e.getMessage());
            rsJson.addProperty("code", e.getCode());
            rsJson.addProperty("errorCode", e.getCode());
            rsJson.addProperty("desc", e.getMessage());
            rsJson.addProperty("link", e.getLink());
            rsJson.addProperty("btnLable", e.getBtnLable());
            rsJson.addProperty("btnAction", e.getBtnAction());
        } catch (RecordExistException e) {
            logger.error(logPrefix + "|ERROR|msisdn=" + msisdn + "|" + e.getMessage());
            rsJson.addProperty("code", 201);
            rsJson.addProperty("errorCode", 201);
            rsJson.addProperty("desc", e.getMessage());
        } catch (Exception e) {
            logger.error(logPrefix + "|ERROR|msisdn=" + msisdn + e.getMessage(), e);
            rsJson = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            rsJson.addProperty("desc", e.getMessage());
        }

        logger.info(logPrefix + "|END|msisdn=" + msisdn + "|reponse: " + rsJson.toString() + "|ExecuteTime: "
                + (System.currentTimeMillis() - start) + " ms");

        rsJson.addProperty("timeServer", ReengUtils.getFormatYyyyMMddHHmmss.get().format(new Date()));
        return ResponseEntity.ok(rsJson);
    }

    @RequestMapping(value = "/getLottPoint", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> getLottPoint(HttpServletRequest request,
                                   @RequestParam("clientType") String clientType,
                                   @RequestParam("revision") String revision,
                                   @RequestParam("timestamp") long timestamp,
                                   @RequestParam(required = false, value = "security") String security) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String logPrefix = LOG_PREFIX + "|LottPoint";
        logger.info(logPrefix + "|START|msisdn=" + msisdn + "|timestamp:" + timestamp + "|security:" + security);
        long start = System.currentTimeMillis();
        JsonObject json = new JsonObject();
        try {
//            checkAuthen(timestamp, security, msisdn, clientType, revision);

            json.addProperty("lottpoint", luckyWheelService.getLottPoint());
            json.addProperty("turnRemain", luckyWheelService.getTurnRemain(msisdn));
            json.addProperty("runningText", luckyWheelService.getRunningText());
            json.addProperty("link", rewardManager.makeShareLink(msisdn));
            json.addProperty("code", 200);
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info(logPrefix + "|ERROR|msisdn=" + msisdn + e.getMessage(), e);
        }

        logger.info(logPrefix + "|END|msisdn=" + msisdn + "|ExecuteTime: "
                + (System.currentTimeMillis() - start) + "ms|RESPONSE: " + json.toString());

        return ResponseEntity.ok(json);
    }

    private String checkAuthen(long timestamp, String security, String msisdn, Object... args) throws ReengNotAuthorizedException {
        if ("+67075269411|0969633777|+67075615473".contains(msisdn)) {
            return "";
        }

        String token = redisService.getUserToken(msisdn);
        StringBuilder sb = new StringBuilder(msisdn);
        for (Object o : args) {
            sb.append(o);
        }
        sb.append(token).append(timestamp);
        String md5String = ReengUtils.encryptMD5(sb.toString());
        if (!rsaService.validate2(msisdn, token, md5String, security)) {
            logger.info(LOG_PREFIX + "|checkAuthen=" + msisdn + "|FAILED|md5String=" + md5String + "|token=" + token + "|" + sb);
            throw new ReengNotAuthorizedException("Authen fail");
        }
        return null;
    }

    private JsonElement jsonResult(WheelCell ws, String lang) {
        JsonObject json = new JsonObject();
        GsonBuilder gson_builder = new GsonBuilder();
        Gson gson = gson_builder.create();

        json.addProperty("id", ws.getId());
        json.addProperty("type", ws.getRewardType());
        json.addProperty("priority", ws.getPriority());
        String desc = ws.getPopupDesc();
        if (lang.equals("rn")) {
            desc = ws.getPopupDesc_rn();
        } else if (lang.equals("fr")) {
            desc = ws.getPopupDesc_fr();
        }
        if (Constant.TYPE_SECRET.equals(ws.getRewardType())) {
            SecretCell secretCell = ws.getSecretCell();
            json.addProperty("icon", secretCell.getPopupIcon());
            json.addProperty("title", secretCell.getPopupTitle());
            json.addProperty("description", desc);
            json.addProperty("btnAction", secretCell.getPopupCloseLabel());
        } else {
            json.addProperty("icon", ws.getPopupIcon());
            json.addProperty("title", ws.getPopupTitle());
            json.addProperty("description", desc);
            json.addProperty("btnAction", ws.getPopupCloseLabel());
            json.addProperty("link", ws.getLink());
        }

        if (Constant.TYPE_LOTT.equals(ws.getRewardType())) {
            json.addProperty("icon", "10-jackpot-grandprize.png");
            if (ws.getRewardValue() == 500) {
                json.addProperty("icon", "10-jackpot-500.png");
            } else if (ws.getRewardValue() == 1000) {
                json.addProperty("icon", "10-jackpot-1000.png");
            }
        }
        return gson.fromJson(json.toString(), JsonElement.class);
    }

    @RequestMapping(value = "/topupData", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    String topupData(HttpServletRequest request,
                     @RequestParam("valid") int valid,
                     @RequestParam("amount") String amount) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);

        try {
            String amount_ = "";
            if (amount.equals("")) {
                amount_ = "2";
            }
            boolean payTopup = merchantService.payTopupData(valid, msisdn, amount_);
            logger.info("topupDataTest|Msisdn|" + msisdn + "|Valid|" + valid + "|Amount|" + amount);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "Success");
            jsonObject.addProperty("data", payTopup);
        } catch (Exception e) {
            logger.error("topupData|Exception|" + e.getMessage(), e);
        }
        result = jsonObject.toString();
        return result;
    }

    @RequestMapping(value = "/syn_package/v2", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    String syn_packageV2(@RequestParam(required = false, value = "security") String security) {

        JsonObject json = new JsonObject();
        try {
            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return json.toString();
            }

            json = synPackageService.getUser();
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info("|ERROR_syn_package|" + e.getMessage(), e);
        }
        return json.toString();
    }

    @RequestMapping(value = "/getImage", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    String getImageSpin() {
        String result = "";
        JsonObject jsonObject = new JsonObject();

        try {
            long start = System.currentTimeMillis();
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "Get Image Success");
            long proc = System.currentTimeMillis() - start;
        } catch (Exception e) {
            logger.error("getImageSpin|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    @RequestMapping(value = "/getLottPoint/dev", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    String getLottPointDev(HttpServletRequest request,
                           @RequestParam("clientType") String clientType,
                           @RequestParam("revision") String revision,
                           @RequestParam("timestamp") long timestamp,
                           @RequestParam(required = false, value = "security") String security) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String logPrefix = LOG_PREFIX + "|LottPoint";
        logger.info(logPrefix + "|START|msisdn=" + msisdn + "|timestamp:" + timestamp + "|security:" + security);
        long start = System.currentTimeMillis();
        JsonObject json = new JsonObject();
        try {
//            checkAuthen(timestamp, security, msisdn, clientType, revision);

            json.addProperty("lottpoint", luckyWheelService.getLottPoint());
            json.addProperty("turnRemain", luckyWheelService.getTurnRemain(msisdn));
            json.addProperty("runningText", luckyWheelService.getRunningText());
            json.addProperty("link", rewardManager.makeShareLink(msisdn));
            json.addProperty("code", 200);
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info(logPrefix + "|ERROR|msisdn=" + msisdn + e.getMessage(), e);
        }

        logger.info(logPrefix + "|END|msisdn=" + msisdn + "|ExecuteTime: "
                + (System.currentTimeMillis() - start) + "ms|RESPONSE: " + json.toString());

        return json.toString();
    }

    //
    @GetMapping("/get/turn")
    @ResponseBody
    public ResponseEntity<?> getTurn(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        return ResponseEntity.ok(luckyWheelService.getTurnRemain(msisdn));
    }

    @GetMapping("/test/spin")
    @ResponseBody
    public ResponseEntity<?> testSpin(@RequestParam("turn") int turn) {
        return ResponseEntity.ok(rewardManager.testSpin(turn));
    }

    @GetMapping("/getConfig")
    @ResponseBody
    public ResponseEntity<?> getConfig(HttpServletRequest request,
                                       @RequestParam("clientType") String clientType,
                                       @RequestParam("revision") String revision,
                                       @RequestParam("timestamp") long timestamp,
                                       @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                       @RequestParam(required = false, value = "security") String security) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            long start = System.currentTimeMillis();
            if (configLoader.getGameEndAt().before(new Date())) {
                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("lucky.spin.201", lang));
            } else {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("desc", "success");
                // Dữ liệu JSON mới của bạn
                String jsonData = "{ \"reward\": [ " +
                                  "{\n" +
                                  "            \"id\": 1,\n" +
                                  "            \"rewardKey\": \"good_luck\",\n" +
                                  "            \"percent\": 74.1,\n" +
                                  "            \"percent_special\": 0.0,\n" +
                                  "            \"rewardName\": \"Good Luck\",\n" +
                                  "            \"rewardType\": \"good_luck\",\n" +
                                  "            \"rewardValue\": 1.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/lucky1.png\",\n" +
                                  "            \"popupTitle\": \"Good Luck\",\n" +
                                  "            \"popupDesc\": \"You didn't win better luck next time\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 1,\n" +
                                  "            \"prizeId\": 14,\n" +
                                  "            \"prizeCode\": \"0\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.0,\n" +
                                  "            \"curReward\": 719083\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 16,\n" +
                                  "            \"rewardKey\": \"money_1\",\n" +
                                  "            \"percent\": 4.4,\n" +
                                  "            \"percent_special\": 4.0,\n" +
                                  "            \"rewardName\": \"100BIF\",\n" +
                                  "            \"rewardType\": \"money_reward\",\n" +
                                  "            \"rewardValue\": 100.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/bif.png\",\n" +
                                  "            \"popupTitle\": \"100BIF\",\n" +
                                  "            \"popupDesc\": \"You won 100BIF for Promotion balance\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 2,\n" +
                                  "            \"prizeId\": 1,\n" +
                                  "            \"prizeCode\": \"FBU_100_ACC10\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.39800914163862444,\n" +
                                  "            \"curReward\": 10680\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 2,\n" +
                                  "            \"rewardKey\": \"money_10\",\n" +
                                  "            \"percent\": 3.5,\n" +
                                  "            \"percent_special\": 2.0,\n" +
                                  "            \"rewardName\": \"1000BIF\",\n" +
                                  "            \"rewardType\": \"money_reward\",\n" +
                                  "            \"rewardValue\": 1000.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/bif.png\",\n" +
                                  "            \"popupTitle\": \"1000BIF\",\n" +
                                  "            \"popupDesc\": \"You won 1000BIF for Promotion balance\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 3,\n" +
                                  "            \"prizeId\": 2,\n" +
                                  "            \"prizeCode\": \"FBU_1000_ACC10\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.9398009141638681,\n" +
                                  "            \"curReward\": 1107\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 3,\n" +
                                  "            \"rewardKey\": \"money_100\",\n" +
                                  "            \"percent\": 2.6,\n" +
                                  "            \"percent_special\": 1.0,\n" +
                                  "            \"rewardName\": \"10000BIF\",\n" +
                                  "            \"rewardType\": \"money_reward\",\n" +
                                  "            \"rewardValue\": 10000.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/bif.png\",\n" +
                                  "            \"popupTitle\": \"10000BIF\",\n" +
                                  "            \"popupDesc\": \"You won 10000BIF for Promotion balance\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 4,\n" +
                                  "            \"prizeId\": 3,\n" +
                                  "            \"prizeCode\": \"FBU_10000_ACC10\",\n" +
                                  "            \"note\": \"big_reward\",\n" +
                                  "            \"odd\": 0.9699004570819341,\n" +
                                  "            \"curReward\": 414\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 4,\n" +
                                  "            \"rewardKey\": \"data_70\",\n" +
                                  "            \"percent\": 3.5,\n" +
                                  "            \"percent_special\": 16.0,\n" +
                                  "            \"rewardName\": \"70MB data\",\n" +
                                  "            \"rewardType\": \"data_reward\",\n" +
                                  "            \"rewardValue\": 70.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/data.png\",\n" +
                                  "            \"popupTitle\": \"70MB\",\n" +
                                  "            \"popupDesc\": \"You won 70MB for Promotion balance\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 5,\n" +
                                  "            \"prizeId\": 6,\n" +
                                  "            \"prizeCode\": \"DATA_70MB_ACC43\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.3980091416386813,\n" +
                                  "            \"curReward\": 10598\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 5,\n" +
                                  "            \"rewardKey\": \"data_100\",\n" +
                                  "            \"percent\": 2.6,\n" +
                                  "            \"percent_special\": 12.0,\n" +
                                  "            \"rewardName\": \"100MB data\",\n" +
                                  "            \"rewardType\": \"data_reward\",\n" +
                                  "            \"rewardValue\": 100.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/data.png\",\n" +
                                  "            \"popupTitle\": \"100MB\",\n" +
                                  "            \"popupDesc\": \"You won 100MB for Promotion balance\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 6,\n" +
                                  "            \"prizeId\": 7,\n" +
                                  "            \"prizeCode\": \"DATA_100MB_ACC43\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.9398009141638681,\n" +
                                  "            \"curReward\": 1223\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 6,\n" +
                                  "            \"rewardKey\": \"data_300\",\n" +
                                  "            \"percent\": 1.7,\n" +
                                  "            \"percent_special\": 6.0,\n" +
                                  "            \"rewardName\": \"300MB data\",\n" +
                                  "            \"rewardType\": \"data_reward\",\n" +
                                  "            \"rewardValue\": 300.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/data.png\",\n" +
                                  "            \"popupTitle\": \"300MB\",\n" +
                                  "            \"popupDesc\": \"You won 300MB for Promotion balance\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 7,\n" +
                                  "            \"prizeId\": 8,\n" +
                                  "            \"prizeCode\": \"DATA_300MB_ACC43\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.9699004570819341,\n" +
                                  "            \"curReward\": 588\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 7,\n" +
                                  "            \"rewardKey\": \"data_500\",\n" +
                                  "            \"percent\": 0.9,\n" +
                                  "            \"percent_special\": 15.0,\n" +
                                  "            \"rewardName\": \"500MB data\",\n" +
                                  "            \"rewardType\": \"data_reward\",\n" +
                                  "            \"rewardValue\": 500.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/data.png\",\n" +
                                  "            \"popupTitle\": \"500MB\",\n" +
                                  "            \"popupDesc\": \"You won 500MB for Promotion balance\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 8,\n" +
                                  "            \"prizeId\": 9,\n" +
                                  "            \"prizeCode\": \"DATA_500MB_ACC43\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.08425647912905898,\n" +
                                  "            \"curReward\": 242\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 8,\n" +
                                  "            \"rewardKey\": \"data_1024\",\n" +
                                  "            \"percent\": 0.4,\n" +
                                  "            \"percent_special\": 14.0,\n" +
                                  "            \"rewardName\": \"1GB data\",\n" +
                                  "            \"rewardType\": \"data_reward\",\n" +
                                  "            \"rewardValue\": 1024.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/data.png\",\n" +
                                  "            \"popupTitle\": \"1GB\",\n" +
                                  "            \"popupDesc\": \"You won 1GB for Promotion balance\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 9,\n" +
                                  "            \"prizeId\": 10,\n" +
                                  "            \"prizeCode\": \"DATA_1GB_ACC43\",\n" +
                                  "            \"note\": \"big_reward\",\n" +
                                  "            \"odd\": 0.3939800914163891,\n" +
                                  "            \"curReward\": 82\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 14,\n" +
                                  "            \"rewardKey\": \"sms_5\",\n" +
                                  "            \"percent\": 1.7,\n" +
                                  "            \"percent_special\": 0.0,\n" +
                                  "            \"rewardName\": \"5 SMS free\",\n" +
                                  "            \"rewardType\": \"sms_reward\",\n" +
                                  "            \"rewardValue\": 5.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/sms.png\",\n" +
                                  "            \"popupTitle\": \"5 SMS\",\n" +
                                  "            \"popupDesc\": \"You won 5 SMS for free\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 10,\n" +
                                  "            \"prizeId\": 4,\n" +
                                  "            \"prizeCode\": \"SMS_5_ACC32\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.39800914163890866,\n" +
                                  "            \"curReward\": 8962\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 15,\n" +
                                  "            \"rewardKey\": \"sms_10\",\n" +
                                  "            \"percent\": 0.9,\n" +
                                  "            \"percent_special\": 0.0,\n" +
                                  "            \"rewardName\": \"10 SMS free\",\n" +
                                  "            \"rewardType\": \"sms_reward\",\n" +
                                  "            \"rewardValue\": 10.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/sms.png\",\n" +
                                  "            \"popupTitle\": \"10 SMS\",\n" +
                                  "            \"popupDesc\": \"You won 10 SMS for free\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 11,\n" +
                                  "            \"prizeId\": 5,\n" +
                                  "            \"prizeCode\": \"SMS_10_ACC32\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.9398009141638681,\n" +
                                  "            \"curReward\": 1104\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 9,\n" +
                                  "            \"rewardKey\": \"fridge\",\n" +
                                  "            \"percent\": 0.0,\n" +
                                  "            \"percent_special\": 30.0,\n" +
                                  "            \"rewardName\": \"1 Fridge\",\n" +
                                  "            \"rewardType\": \"lott\",\n" +
                                  "            \"rewardValue\": 1.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/fridge.png\",\n" +
                                  "            \"popupTitle\": \"Fridge\",\n" +
                                  "            \"popupDesc\": \"You won a FRIDGE\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 12,\n" +
                                  "            \"prizeId\": 12,\n" +
                                  "            \"prizeCode\": \"0\",\n" +
                                  "            \"note\": \"lott\",\n" +
                                  "            \"odd\": 0.0,\n" +
                                  "            \"curReward\": 0\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 17,\n" +
                                  "            \"rewardKey\": \"tv\",\n" +
                                  "            \"percent\": 0.0,\n" +
                                  "            \"percent_special\": 0.0,\n" +
                                  "            \"rewardName\": \"1 SmartTV\",\n" +
                                  "            \"rewardType\": \"lott\",\n" +
                                  "            \"rewardValue\": 1.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/tv.png\",\n" +
                                  "            \"popupTitle\": \"SmartTV\",\n" +
                                  "            \"popupDesc\": \"You won a SMART TELEVISION\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 13,\n" +
                                  "            \"prizeId\": 0,\n" +
                                  "            \"note\": \"lott\",\n" +
                                  "            \"odd\": 0.0,\n" +
                                  "            \"curReward\": 0\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 10,\n" +
                                  "            \"rewardKey\": \"lumi_loto\",\n" +
                                  "            \"percent\": 0.0,\n" +
                                  "            \"percent_special\": 0.0,\n" +
                                  "            \"rewardName\": \"LumiLoto\",\n" +
                                  "            \"rewardType\": \"lumi_loto\",\n" +
                                  "            \"rewardValue\": 1.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/loto.png\",\n" +
                                  "            \"popupTitle\": \"LumiLoto\",\n" +
                                  "            \"popupDesc\": \"You won 1 LumiLoto ticket\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 14,\n" +
                                  "            \"prizeId\": 11,\n" +
                                  "            \"prizeCode\": \"LOTO_RANDOM_TICKET\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.39800914163862444,\n" +
                                  "            \"curReward\": 0\n" +
                                  "        },\n" +
                                  "        {\n" +
                                  "            \"id\": 12,\n" +
                                  "            \"rewardKey\": \"turn\",\n" +
                                  "            \"percent\": 3.5,\n" +
                                  "            \"percent_special\": 0.0,\n" +
                                  "            \"rewardName\": \"1 turn free\",\n" +
                                  "            \"rewardType\": \"turn\",\n" +
                                  "            \"rewardValue\": 1.0,\n" +
                                  "            \"rewardPerDay\": 0,\n" +
                                  "            \"totalReward\": 0,\n" +
                                  "            \"popupIcon\": \"https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/turn.png\",\n" +
                                  "            \"popupTitle\": \"Turn\",\n" +
                                  "            \"popupDesc\": \"You received 1 turn extra\",\n" +
                                  "            \"popupCloseLabel\": \"Agree\",\n" +
                                  "            \"priority\": 15,\n" +
                                  "            \"prizeId\": 13,\n" +
                                  "            \"prizeCode\": \"0\",\n" +
                                  "            \"note\": \"0\",\n" +
                                  "            \"odd\": 0.0,\n" +
                                  "            \"curReward\": 8\n" +
                                  "        }" +
                                  " ] }";

                // Chuyển đổi dữ liệu JSON thành JsonObject
                JsonObject newJsonObject = JsonParser.parseString(jsonData).getAsJsonObject();
                jsonObject.add("reward", newJsonObject.get("reward"));
                jsonObject.addProperty("currentCampaign", configLoader.getCurrentCampaign());
                jsonObject.addProperty("freeTurnDaily", configLoader.getFreeTurnDaily());
                jsonObject.addProperty("reward_number", luckyWheelService.getTurnRemain(msisdn));
                jsonObject.addProperty("background", appConfig.getCdnDomainUrl() + configLoader.getBackground());
                jsonObject.addProperty("circle", appConfig.getCdnDomainUrl() + configLoader.getCircle());
                jsonObject.addProperty("rule", configLoader.getRule());
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                jsonObject.addProperty("game_start_at", sdf.format(configLoader.getGameStartAt()));
                jsonObject.addProperty("game_end_at", sdf.format(configLoader.getGameEndAt()));
            }
            long proc = System.currentTimeMillis() - start;
            logger.info("getConfig|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getConfig|Msisdn|" + msisdn + "|Exception|" + e
                    .getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "fail");
            jsonObject.add("reward", new JsonArray());
            jsonObject.addProperty("background", "");
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/get/his")
    @ResponseBody
    public ResponseEntity<?> getHistoryLuckySpin(HttpServletRequest request,
                                                 @RequestParam("page") int page,
                                                 @RequestParam("size") int size,
                                                 @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            logger.info("getHistoryLuckySpin|Msisdn|" + msisdn + "|Page|" + page + "|Size|" + size + "|Lang|" + lang);
            List<LuckySpinLog> list = luckyWheelService.getHisSpin(msisdn, page, size, lang);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.add("data", new Gson().toJsonTree(list));
            long proc = System.currentTimeMillis() - start;
            logger.info("getHistoryLuckySpin|Msisdn|" + msisdn + "|Page|" + page + "|Size|" + size + "|Lang|" + lang + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getHistoryLuckySpin|Msisdn|" + msisdn + "|Page|" + page + "|Size|" + size + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "fail");
            jsonObject.add("data", new JsonArray());
        }
        return ResponseEntity.ok(jsonObject);
    }

    @RequestMapping(value = "/claim/reward", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> claimReward(HttpServletRequest request,
                                  @RequestParam("rewardId") String rewardId,
                                  @RequestParam("clientType") String clientType,
                                  @RequestParam("revision") String revision,
                                  @RequestParam("timestamp") long timestamp,
                                  @RequestParam(required = false, value = "security") String security,
                                  @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                  @RequestHeader("auth-api-key") String authApiKey) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        long start = System.currentTimeMillis();
        logger.info("claimReward|msisdn|" + msisdn + "|Id|" + rewardId + "|timestamp|" + timestamp + "|Language|" + lang + "|security=" + security + "|START");
        JsonObject rsJson = new JsonObject();
        try {
            if (StringUtils.isNotEmpty(security)) {
//                checkAuthen(timestamp, security, msisdn, clientType, revision);
            }
            rsJson = luckyWheelService.claimReward(msisdn, rewardId, lang);
            long proc = System.currentTimeMillis() - start;
            logger.info("claimReward|msisdn|" + msisdn + "|Id|" + rewardId + "|timestamp|" + timestamp + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("claimReward|msisdn|" + msisdn + "|Id|" + rewardId + "|timestamp|" + timestamp + "|Exception|" + e.getMessage(), e);
            rsJson = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
        return ResponseEntity.ok(rsJson);
    }

    @RequestMapping(value = "/reload-config-v2", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> reloadConfigV2(@RequestParam("security") String security) {
        JsonObject jsonObject = new JsonObject();
        try {

            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return ResponseEntity.ok(jsonObject);
            }
            rewardManager.reloadRewardConfig();
            jsonObject.addProperty("code", 200);
            jsonObject.add("data", new Gson().toJsonTree(configLoader.getListReward()));
            return ResponseEntity.ok(jsonObject);
        } catch (Exception e) {
            logger.error("reloadConfigV2|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.add("data", new JsonArray());
            return ResponseEntity.ok(jsonObject);
        }
    }

    @RequestMapping(value = "/resolve-odd-reward", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> resolveOddReward(@RequestParam("security") String security) {
        JsonObject jsonObject = new JsonObject();
        try {

            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return ResponseEntity.ok(jsonObject);
            }
            rewardManager.resolveOddReward();
            jsonObject.addProperty("code", 200);
            jsonObject.add("data", new Gson().toJsonTree(configLoader.getListReward()));
            return ResponseEntity.ok(jsonObject);
        } catch (Exception e) {
            logger.error("resolveOddReward|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.add("data", new JsonArray());
            return ResponseEntity.ok(jsonObject);
        }
    }

    @GetMapping("/test/oa")
    @ResponseBody
    public ResponseEntity<?> testOAContent() {
        JsonObject jsonObject = new JsonObject();
        JsonArray jsonElements = new JsonArray();
        List<WheelCell> list = configLoader.getListReward();
        for (WheelCell cell : list) {
            JsonObject object = new JsonObject();
            object.addProperty("key", cell.getRewardKey());
            if (!cell.getRewardType().equals("lott")) {
                String msg_en = errorUtils.getErrorDesc("lucky.spin." + cell.getRewardType(), "en");
                msg_en = msg_en.replace("XXX", String.valueOf(cell.getRewardValue()));
                object.addProperty("en", msg_en);
                String msg_fr = errorUtils.getErrorDesc("lucky.spin." + cell.getRewardType(), "fr");
                msg_fr = msg_fr.replace("XXX", String.valueOf(cell.getRewardValue()));
                object.addProperty("fr", msg_fr);
                String msg_rn = errorUtils.getErrorDesc("lucky.spin." + cell.getRewardType(), "rn");
                msg_rn = msg_rn.replace("XXX", String.valueOf(cell.getRewardValue()));
                object.addProperty("rn", msg_rn);
                jsonElements.add(object);
            } else {
                String msg_en = errorUtils.getErrorDesc("lucky.spin.lott." + cell.getRewardKey(), "en");
                msg_en = msg_en.replace("XXX", String.valueOf(cell.getRewardValue()));
                object.addProperty("en", msg_en);
                String msg_fr = errorUtils.getErrorDesc("lucky.spin.lott." + cell.getRewardKey(), "fr");
                msg_fr = msg_fr.replace("XXX", String.valueOf(cell.getRewardValue()));
                object.addProperty("fr", msg_fr);
                String msg_rn = errorUtils.getErrorDesc("lucky.spin.lott." + cell.getRewardKey(), "rn");
                msg_rn = msg_rn.replace("XXX", String.valueOf(cell.getRewardValue()));
                object.addProperty("rn", msg_rn);
                jsonElements.add(object);
            }
        }
        jsonObject.addProperty("code", 200);
        jsonObject.addProperty("desc", "success");
        jsonObject.add("data", jsonElements);
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/package/list")
    @ResponseBody
    public ResponseEntity<?> getPackage(HttpServletRequest request,
                                        @RequestParam("page") int page,
                                        @RequestParam("size") int size,
                                        @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                        @RequestParam(value = "clientType", required = false, defaultValue = "Android") String clientType,
                                        @RequestParam(value = "revision", required = false, defaultValue = "15583") String revision,
                                        @RequestParam("timestamp") long timestamp) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            long start = System.currentTimeMillis();
            List<Package> list = luckyWheelService.getListPackage(page, size, lang, msisdn);
            if (list.size() > 0) {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("success.pkg.for.you", lang));
                jsonObject.add("data", new Gson().toJsonTree(list));
                jsonObject.addProperty("partnerId", appConfig.getRingmePartnerId());
                if (clientType.equalsIgnoreCase("ANDROID") || clientType.equalsIgnoreCase("IOS")) {
                    jsonObject.addProperty("appId", appConfig.getLuckySpinMiniAppIdApp());
                } else {
                    jsonObject.addProperty("appId", appConfig.getLuckySpinMiniAppIdWeb());
                }
            } else {
                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("desc", "empty");
                jsonObject.add("data", new JsonArray());
                jsonObject.addProperty("partnerId", "");
                jsonObject.addProperty("appId", "");
            }
            long proc = System.currentTimeMillis() - start;
            logger.info("getPackage|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
            return ResponseEntity.ok().body(jsonObject);
        } catch (Exception e) {
            logger.error("getPackage|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonArray());
            return ResponseEntity.badRequest().body(jsonObject);
        }
    }
}
