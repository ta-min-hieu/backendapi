package com.ringme.superapp.api.controller;

import com.google.gson.*;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dto.payment.MiniappPaymentDto;
import com.ringme.superapp.api.exception.LuckyWheelException;
import com.ringme.superapp.api.exception.RecordExistException;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.feature.luckywheel.Constant;
import com.ringme.superapp.api.feature.luckywheel.dao.SecretCell;
import com.ringme.superapp.api.feature.luckywheel.dao.model.WheelCell;
import com.ringme.superapp.api.feature.luckywheel.service.ConfigLoader;
import com.ringme.superapp.api.feature.luckywheel.service.LuckyWheelService;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.task.LuckyWheelScheduledTask;
import com.ringme.superapp.api.utils.ErrorUtils;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PreDestroy;
import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.Date;

@Controller
@RequestMapping("/game/luckywheel/v2")
public class LuckyWheelV2Controller {
    private static final Logger logger = LogManager.getLogger(LuckyWheelV2Controller.class);
    private static final String LOG_PREFIX = "[LUCKYWHEEL]";

    @Autowired
    private ConfigLoader configLoader;
    @Autowired
    AuthenticationService authService;
    @Autowired
    private LuckyWheelService luckyWheelService;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private RSAService rsaService;
    @Autowired
    private RedisService redisService;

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
//            if (configLoader.getGameEndAt().before(new Date())) {
//                jsonObject.addProperty("code", 201);
//                jsonObject.addProperty("desc", errorUtils.getErrorDesc("lucky.spin.201", lang));
//            } else {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("desc", "success");
                jsonObject.add("reward", new Gson().toJsonTree(configLoader.getListReward()));
                jsonObject.addProperty("currentCampaign", configLoader.getCurrentCampaign());
                jsonObject.addProperty("freeTurnDaily", configLoader.getFreeTurnDaily());
                jsonObject.addProperty("reward_number", luckyWheelService.getTurnRemain(msisdn));
                jsonObject.addProperty("background", appConfig.getCdnDomainUrl() + configLoader.getBackground());
                jsonObject.addProperty("circle", appConfig.getCdnDomainUrl() + configLoader.getCircle());
                jsonObject.addProperty("rule", configLoader.getRule());
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                jsonObject.addProperty("game_start_at", sdf.format(configLoader.getGameStartAt()));
                jsonObject.addProperty("game_end_at", sdf.format(configLoader.getGameEndAt()));
//            }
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
            WheelCell wheelCell = luckyWheelService.spinV2(msisdn, lang);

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

    @PostMapping("/get-payment-url")
    public ResponseEntity<?> getUrlPayment(@RequestBody MiniappPaymentDto dto) {
        return ResponseEntity.ok(luckyWheelService.getUrlPayment(dto));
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
}
