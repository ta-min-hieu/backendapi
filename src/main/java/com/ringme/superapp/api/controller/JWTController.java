package com.ringme.superapp.api.controller;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.UsersLumicare;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dto.DataRs;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.feature.gameprize.dao.GamePrizeDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.PaymentLog;
import com.ringme.superapp.api.feature.luckywheel.service.*;
import com.ringme.superapp.api.feature.luckywheel.service.ConfigLoader;
import com.ringme.superapp.api.feature.luckywheel.service.RewardManager;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.service.lumicare.LumicareService;
import com.ringme.superapp.api.service.payment.MiniAppService;
import com.ringme.superapp.api.utils.JsonResult;
import com.ringme.superapp.api.utils.RSAEncryptUtil;
import com.ringme.superapp.api.utils.SecurityUtil;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Calendar;

@RestController
@Log4j2
@RequestMapping("/without-bearer")
public class JWTController {
    @Autowired
    UserInfoService userInfoService;
    @Autowired
    private AppConfig config;
    @Autowired
    private GamePrizeDao gamePrizeDao;
    @Autowired
    private ConfigLoader configLoader;
    @Autowired
    private RewardManager rewardManager;
    @Autowired
    MiniAppService miniAppService;
    @Autowired
    private LuckyWheelService luckyWheelService;
    @Autowired
    private TurnsManager turnsManager;
    @Autowired
    LumicareService lumicareSevice;

    @PostMapping(value = "/request-jwt")
    public ResponseEntity<?> requestJWT(
            @RequestHeader(value = "appName", required = false) String appName,
            @RequestParam("username") String msisdn,
            @RequestParam("cert") String clientSecurity,
            @RequestParam("timestamp") long timestamp) throws Exception {
        long now = System.currentTimeMillis();

        if ((now - timestamp) > 120000) {
            log.warn("User (" + msisdn + "): The request has been expired (" + (now - timestamp) + ")");
            return ResponseEntity.status(403).body(new JsonResult(400, "Your request has been expired (" + (now - timestamp) + ")"));
        }

        String token;

        if(appName == null || appName.isEmpty()) {
            User user = userInfoService.getUserInfo(msisdn);
            if (user == null || user.getActive() != 1 || StringUtils.isEmpty(user.getToken())) {
                log.warn("User (" + msisdn + ") is not found or authorized");
                return ResponseEntity.status(403).body(new JsonResult(400, "User (" + msisdn + ") is not found or authorized"));
            }
            appName = "myLumitel";
            token = user.getToken();
        } else {
            UsersLumicare usersLumicare = lumicareSevice.getUserInfoLumicare(msisdn);
            token = usersLumicare.getToken();
            appName = "lumicare";
        }

        String paramCheck = msisdn + token + timestamp;
        String valueOnServer = SecurityUtil.md5Encrypt(paramCheck);
        if (!clientSecurity.equals(valueOnServer)) {
            log.warn("TOKEN NOT VALID: C: {}, S: {} ==> {}", clientSecurity, paramCheck, valueOnServer);
            return ResponseEntity.status(403).body(new JsonResult(400, "Your token is not valid"));
        }

        String jwtKey = config.getJwtSecretKey();
        Calendar cal = Calendar.getInstance();

        if(msisdn.equals("+25768723954"))
            cal.add(Calendar.MINUTE, 5);
        else
            cal.add(Calendar.MINUTE, config.getJwtExpireDuration());
        String plainText = msisdn + "@@" + cal.getTime().getTime() + "@@" + token;
//        log.info("Plain Text: {}", plainText);
        String data = SecurityUtil.rsaEncrypt(plainText);

        String jwtToken = JWT.create()
                .withSubject(msisdn)
                .withClaim("data", data)
                .withClaim("app", appName)
                .withExpiresAt(cal.getTime())
                .sign(Algorithm.HMAC256(jwtKey));

        return ResponseEntity.ok(new JsonResult(200, jwtToken));
    }

    @PostMapping("/game/board/reset")
    @ResponseBody
    public ResponseEntity<?> resetGameBoard() {
        gamePrizeDao.resetGameBoard();
        return ResponseEntity.ok("OK");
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
            log.error("resolveOddReward|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.add("data", new JsonArray());
            return ResponseEntity.ok(jsonObject);
        }
    }

    @GetMapping(value = "/lucky-wheel-login-by-superapp-acc")
    public ResponseEntity<?> luckyWheelLoginBySAUser(
            @RequestParam("sauser") String msisdn,
            @RequestParam("satoken") String token,
            @RequestParam("pid") Integer partnerId) throws Exception {
        log.info("user: {}, token: {}, partnerId: {}", msisdn, token, partnerId);
        Partner partner = miniAppService.getPartnerById(partnerId);

        long timestamp = System.currentTimeMillis();
        String paramCheck = msisdn + token + timestamp + partner.getToken();

        String sec = SecurityUtil.md5Encrypt(paramCheck);
        if (!miniAppService.validatePartnerSignatureSso(msisdn, partner, token, timestamp, sec)) {
            log.error("Signature invalid, msisdn|{}|partner|{}|timestamp|{}|sec|{}|saToken|{}", msisdn, partner, timestamp, sec, token);
            return ResponseEntity.status(403).body(new JsonResult(400, "User (" + msisdn + ") is signature invalid"));
        }

        SecurityUtil.validateToken(token, partner.getToken() + config.getSecPaymentKey());

        User user = userInfoService.getUserInfo(msisdn);
        if(user == null || user.getActive() != 1 || StringUtils.isEmpty(user.getToken())) {
            log.warn("User (" + msisdn + ") is not found or authorized");
            return ResponseEntity.status(403).body(new JsonResult(400, "User (" + msisdn + ") is not found or authorized"));
        }

        String jwtKey = config.getJwtSecretKey();
        Calendar cal = Calendar.getInstance();

        cal.add(Calendar.MINUTE, 120);
        String plainText = msisdn + "@@" + cal.getTime().getTime() + "@@" + user.getToken();
        log.info("Plain Text: {}", plainText);
        String data = SecurityUtil.rsaEncrypt(plainText);

        String newJwt = JWT.create()
                .withSubject(msisdn)
                .withClaim("data", data)
                .withExpiresAt(cal.getTime())
                .sign(Algorithm.HMAC256(jwtKey));

        return ResponseEntity.ok(new JsonResult(200, newJwt));
    }

    @PostMapping("/luckyspin/call-back")
    @ResponseBody
    public ResponseEntity<?> paymentCallback(@RequestBody DataRs data) {
        JsonObject jsonObject = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            luckyWheelService.handlePayment(data.getPartnerToken());
            long proc = System.currentTimeMillis() - start;
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "Success");
            log.info("paymentCallback|Data|" + data.getPartnerToken() + "|ExecuteTime|" + proc);
            return ResponseEntity.ok().body(jsonObject);
        } catch (Exception e) {
            log.error("paymentCallback|Data|" + data.getPartnerToken() + "|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Fail");
            return ResponseEntity.badRequest().body(jsonObject);
        }
    }

    @PostMapping("/luckyspin/call-back-v2")
    @ResponseBody
    public ResponseEntity<?> paymentCallbackV2(@RequestBody PaymentLog data) {
        JsonObject jsonObject = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            luckyWheelService.handlePaymentV2(data);
            long proc = System.currentTimeMillis() - start;
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "Success");
            log.info("paymentCallback|Data|" + data + "|ExecuteTime|" + proc);
            return ResponseEntity.ok().body(jsonObject);
        } catch (Exception e) {
            log.error("paymentCallback|Data|" + data + "|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Fail");
            return ResponseEntity.badRequest().body(jsonObject);
        }
    }

    @GetMapping("/get/encode")
    @ResponseBody
    public ResponseEntity<?> getEncode(@RequestParam("transaction") String transaction,
                                       @RequestParam("type") String type,
                                       @RequestParam("saUser") String saUser,
                                       @RequestParam("package") String package_,
                                       @RequestParam("appId") String appId,
                                       @RequestParam("amount") String amount,
                                       @RequestParam("status") String status,
                                       @RequestParam("time") String time,
                                       @RequestParam("token") String partner_token) {
        JsonObject jsonObject = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            JsonObject jsonData = new JsonObject();

            jsonData.addProperty("transaction", transaction);
            jsonData.addProperty("type", type);
            jsonData.addProperty("saUser", saUser);
            jsonData.addProperty("package", package_);
            jsonData.addProperty("appId", appId);
            jsonData.addProperty("amount", amount);
            jsonData.addProperty("status", status);
            jsonData.addProperty("time", time);
            String token = RSAEncryptUtil.encryptAES(jsonData.toString(), partner_token);
            long proc = System.currentTimeMillis() - start;
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "Success");
            jsonObject.addProperty("token", token);
            log.info("paymentCallback|Data|" + jsonData + "|ExecuteTime|" + proc);
            return ResponseEntity.ok().body(jsonObject);
        } catch (Exception e) {
            log.error("paymentCallback|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Fail");
            return ResponseEntity.badRequest().body(jsonObject);
        }
    }

    @PostMapping("/reload/lucky/spin/turn")
    @ResponseBody
    public ResponseEntity<?> reloadTurnPaid(@RequestParam("security") String security) {
        try {
            if (!security.equals("upuqWcrKmOYUdE6JZret")){
                return ResponseEntity.ok("Fail");
            }
            turnsManager.reloadTurnPaid();
        } catch (Exception e) {
            log.error("reloadTurnPaid|Security|" + security + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok("OK");
    }

    @RequestMapping(value = "/test", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody
    ResponseEntity<?> test(@RequestParam("msisdn") String msisdn,
                           @RequestParam("action") String action,
                           @RequestParam(required = false, value = "security") String security) {

        JsonObject json = new JsonObject();
        try {
            log.info("test|msisdn=" + msisdn + ",action=" + action);
            if (!"wK9rtEbKS2cazV7NSvt6".equals(security)) {
                return ResponseEntity.ok(json);
            }

            if ("reset_cache".equals(action)) {
                turnsManager.resetCache(msisdn);
            }
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            log.info("|ERROR|msisdn=" + msisdn + e.getMessage(), e);
        }
        return ResponseEntity.ok(json);
    }
}
