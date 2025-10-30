package com.ringme.superapp.api.service.wallet;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.config.Configuration4Kakoak;
import com.ringme.superapp.api.dao.mongo.DailyQuestCollection;
import com.ringme.superapp.api.dao.mongo.entity.BuyPack;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.service.MyTelemorService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.RegisterPackageService;
import com.ringme.superapp.api.service.wallet.dto.*;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.HttpConnectionManager;
import org.apache.commons.httpclient.MultiThreadedHttpConnectionManager;
import org.apache.commons.httpclient.methods.PostMethod;
import org.apache.commons.httpclient.methods.StringRequestEntity;
import org.apache.commons.httpclient.params.HttpConnectionManagerParams;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.security.InvalidParameterException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class WalletService {
    private static final Logger regVasLog = LogManager.getLogger("regVasLog");

    private static final Logger logger = LogManager.getLogger(WalletService.class);
    //    private static final String API_TOPUP               = "http://10.226.46.44:8263/merchant/paymentTopUp";
//    private static final String API_TRANSFER            = "http://10.226.46.44:8263/merchant/paymentQrCode";
//    private static final String API_SEND_OTP            = "http://10.226.46.44:8263/merchant/sendOtp";
//    private static final String API_GET_HISTORY         = "http://10.226.46.44:8263/merchant/getHistory";
//    private static final String API_GET_ACCOUNT_INFO    = "http://10.226.46.44:8263/merchant/getAccountInfor";
//    private static final String API_GET_TOKEN           = "http://10.226.46.44:8263/merchant/oauth/token";
    @Autowired
    private Configuration4Kakoak timorCfg;
    private static final String sKey = "b0d7d736a39f0321026432df3ef48424039119ec";

    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    private RedisService redisService;
    @Autowired
    private UsersDao usersDao;
    private HttpClient httpclient;
    private MultiThreadedHttpConnectionManager connectionManager = new MultiThreadedHttpConnectionManager();
    private HttpClient httpTransport;
    @Autowired
    private MyTelemorService myTelemorService;
    @Autowired
    private DailyQuestCollection dailyQuestCollection;
    @Autowired
    private Configuration4Burundi configuration4Timor;
    @Autowired
    private RegisterPackageService registerPackageService;

    @PostConstruct
    public void init() {
        HttpConnectionManagerParams params = connectionManager.getParams();
        params.setConnectionTimeout(10000);
        params.setMaxTotalConnections(200);
        params.setDefaultMaxConnectionsPerHost(100);
        connectionManager.setParams(params);
        httpclient = new HttpClient(this.connectionManager);
    }

    private void instanceHttpTransport() {
        if (httpTransport == null) {
            httpTransport = new HttpClient(new MultiThreadedHttpConnectionManager());
            HttpConnectionManager conMgr = httpTransport.getHttpConnectionManager();
            HttpConnectionManagerParams conPars = conMgr.getParams();
            conPars.setConnectionTimeout(10000);
            conPars.setSoTimeout(120000);
        }
    }

    private static String checkMsisdn(String oldMsisdn) {
        String[] arr = oldMsisdn.split("\\+");
        if (arr.length == 2) {
            return arr[1];
        }
        return oldMsisdn;
    }

    public Map<String, Object> transfer(String fromMsisdn, String toMsisdn,
                                        String fromRoleId, String toRoleId, String content,
                                        String amount, String pin, String otp) {
        Map<String, Object> map = null;
        toMsisdn = checkMsisdn(toMsisdn);
        String log = "fromMsisdn=" + fromMsisdn + "|toMsisdn=" + toMsisdn + "|fromRoleId=" + fromRoleId +
                "|toRoleId=" + toRoleId + "|content=" + content + "|amount=" + amount + "|pin=" + pin + "|otp=" + otp + "|";
        try {

            String url = timorCfg.get_MOSAN_API_TRANSFER();

            logger.info("transfer|" + log + "url=" + url + "|START");
            Map<String, Object> token = getToken();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Connection", "close");
            headers.set("Authorization", "Bearer " + token.get("access_token"));
            PaymentRequest pr = PaymentRequest.builder()
                    .fromMsisdn(fromMsisdn)
                    .fromRoleId(fromRoleId)
                    .toMsisdn(toMsisdn)
                    .toRoleId(toRoleId)
                    .content(content)
                    .otp(otp)
                    .pin(pin)
                    .amount(amount)
                    .build();
            String json = new Gson().toJson(pr);

            String authCode = Test.GetHmac(json, sKey);

            headers.set("Signature", authCode);

            HttpEntity<PaymentRequest> formEntity = new HttpEntity<>(pr, headers);

            ResponseEntity<Map> ret = restTemplate.exchange(url, HttpMethod.POST, formEntity, Map.class);
            if (ret.getStatusCode() == HttpStatus.OK) {
                map = ret.getBody();

                logger.info("transfer|" + log + "httpCode: {} | body: {}", ret.getStatusCode(), new Gson().toJson(map));
                return map;
            }
        } catch (HttpStatusCodeException ex) {
            logger.error("transfer ERROR | " + log + "restTemplate exchange failed " +
                            "| httpstatus : {} | responseBody : {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
            String json = ex.getResponseBodyAsString();

            Map myMap = new Gson().fromJson(json, Map.class);

            map = new HashMap<>();
            map.put("status", myMap.get("status"));
            map.put("message", String.valueOf(myMap.get("message")));
            map.put("result", null);
        } catch (Exception ex) {
            logger.error("transfer ERROR |" + log + "error = {}", ex.getMessage(), ex);
        }
        return map;
    }

    public Map<String, Object> sendOtp(String msisdn, String roleId) {
        Map<String, Object> map = null;
        String log = "msisdn=" + msisdn + "|roleId=" + roleId + "|";
        try {

            String url = timorCfg.get_MOSAN_API_SEND_OTP();

            logger.info("sendOTP|" + log + "url=" + url + "|START");
            Map<String, Object> token = getToken();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Connection", "close");
            headers.set("Authorization", "Bearer " + token.get("access_token"));
            SendOTP sendOTP = SendOTP.builder()
                    .msisdn(msisdn)
                    .roleId(roleId)
                    .build();
            String json = new Gson().toJson(sendOTP);

            String authCode = Test.GetHmac(json, sKey);

            headers.set("Signature", authCode);

            HttpEntity<SendOTP> formEntity = new HttpEntity<>(sendOTP, headers);

            ResponseEntity<Map> ret = restTemplate.exchange(url, HttpMethod.POST, formEntity, Map.class);
            if (ret.getStatusCode() == HttpStatus.OK) {
                map = ret.getBody();

                logger.info("sendOtp |" + log + "httpCode: {} | body: {}", ret.getStatusCode(), new Gson().toJson(map));
                return map;
            }
        } catch (HttpStatusCodeException ex) {
            logger.error("sendOTP ERROR |" + log + " restTemplate exchange failed " +
                            "| httpstatus : {} | responseBody : {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
            String json = ex.getResponseBodyAsString();

            Map myMap = new Gson().fromJson(json, Map.class);

            map = new HashMap<>();
            map.put("status", myMap.get("status"));
            map.put("message", String.valueOf(myMap.get("message")));
            map.put("result", null);
        } catch (Exception ex) {
            logger.error("sendOTP ERROR |" + log + "error = {}", ex.getMessage(), ex);
        }
        return map;
    }

    public Map<String, Object> topup(String msisdn, String roleId, String amount,
                                     String pin, String otp) {
        Map<String, Object> map = null;
        String log = "msisdn=" + msisdn + "|roleId=" + roleId + "|amount=" + amount + "|pin=" + pin + "|otp=" + otp + "|";
        try {
            String url = timorCfg.get_MOSAN_API_TOPUP();

            logger.info("topup|" + log + "url=" + url + "|START");
            Map<String, Object> token = getToken();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Connection", "close");
            headers.set("Authorization", "Bearer " + token.get("access_token"));
            PaymentTopUp pt = PaymentTopUp.builder()
                    .msisdn(msisdn)
                    .amount(amount)
                    .roleId(roleId)
                    .otp(otp)
                    .pin(pin)
                    .build();
            String json = new Gson().toJson(pt);

            String authCode = Test.GetHmac(json, sKey);

            headers.set("Signature", authCode);


            HttpEntity<PaymentTopUp> formEntity = new HttpEntity<>(pt, headers);

            ResponseEntity<Map> ret = restTemplate.exchange(url, HttpMethod.POST, formEntity, Map.class);
            if (ret.getStatusCode() == HttpStatus.OK) {
                map = ret.getBody();

                logger.info("topup |" + log + "httpCode: {} | body: {}", ret.getStatusCode(), new Gson().toJson(map));
                return map;
            }
        } catch (HttpStatusCodeException ex) {
            logger.error("topup ERROR |" + log + "restTemplate exchange failed " +
                            "| httpstatus : {} | responseBody : {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
            String json = ex.getResponseBodyAsString();

            Map myMap = new Gson().fromJson(json, Map.class);

            map = new HashMap<>();
            map.put("status", myMap.get("status"));
            map.put("message", String.valueOf(myMap.get("message")));
            map.put("result", null);

        } catch (Exception ex) {
            logger.error("topup ERROR |" + log + " error = {}", ex.getMessage(), ex);
        }
        return map;
    }

    public Map<String, Object> getAccountInfo(String msisdn, String roleId) {
        Map<String, Object> map = null;
        String log = "msisdn=" + msisdn + "|roleId=" + roleId + "|";
        try {

            String url = timorCfg.get_MOSAN_API_GET_ACCOUNT_INFO();

            logger.info("getAccountInfo | " + log + "url=" + url + "|START");
            Map<String, Object> token = getToken();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Connection", "close");
            headers.set("Authorization", "Bearer " + token.get("access_token"));
            RequestAccountInfo rai = RequestAccountInfo
                    .builder()
                    .msisdn(msisdn)
                    .roleId(roleId)
                    .build();
            String json = new Gson().toJson(rai);

            String authCode = Test.GetHmac(json, sKey);
            headers.set("Signature", authCode);

            HttpEntity<RequestAccountInfo> formEntity = new HttpEntity<>(rai, headers);
            logger.info("getAccountInfo|DEBUG|" + log + "|Request|" + formEntity);
            ResponseEntity<Map> ret = restTemplate.exchange(url, HttpMethod.POST, formEntity, Map.class);
            logger.info("getAccountInfo|DEBUG|" + log + "|Response|" + ret);
            if (ret.getStatusCode() == HttpStatus.OK) {
                map = ret.getBody();
                logger.info("getAccountInfo|DEBUG|{}|httpCode: {} | body: {}", log, ret.getStatusCode(), new Gson().toJson(map));
                return map;
            }
        } catch (HttpStatusCodeException ex) {
            logger.error("getAccountInfo|ERROR|" + log + "restTemplate exchange failed " +
                            "| httpstatus : {} | responseBody : {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
            String json = ex.getResponseBodyAsString();

            Map myMap = new Gson().fromJson(json, Map.class);

            map = new HashMap<>();
            map.put("status", myMap.get("status"));
            map.put("message", String.valueOf(myMap.get("message")));
            map.put("result", null);
        } catch (Exception ex) {
            logger.error("getAccountInfo ERROR|" + log + "error = {}", ex.getMessage(), ex);
        }
        return map;
    }

    public Map<String, Object> getHistory(String msisdn, String roleId, String fromDate, String toDate,
                                          String page, String status, String pageSize, String processCode) {
        Map<String, Object> map = null;
        String log = "msisdn=" + msisdn + "|roleId=" + roleId + "|fromDate=" + fromDate + "|toDate=" + toDate + "|page=" + page +
                "|status=" + status + "|pageSize=" + pageSize + "|processCode=" + processCode + "|";
        try {

            String url = timorCfg.get_MOSAN_API_GET_HISTORY();

            logger.info("getHistory|" + log + "url=" + url + "|START");
            Map<String, Object> token = getToken();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Connection", "close");
            headers.set("Authorization", "Bearer " + token.get("access_token"));
            headers.setContentType(MediaType.APPLICATION_JSON);
            RequestHistory rh = RequestHistory.builder()
                    .msisdn(msisdn)
                    .roleId(roleId)
                    .fromDate(fromDate)
                    .toDate(toDate)
                    .page(page)
                    .status(status)
                    .pageSize(pageSize)
                    .build();

            String json = new Gson().toJson(rh);
            logger.info("RequestHistory=" + json);
            String authCode = Test.GetHmac(json, sKey);
            headers.set("Signature", authCode);

            HttpEntity<RequestHistory> formEntity = new HttpEntity<>(rh, headers);

            ResponseEntity<Map> ret = restTemplate.exchange(url, HttpMethod.POST, formEntity, Map.class);
            if (ret.getStatusCode() == HttpStatus.OK) {
                map = ret.getBody();

                logger.info("getHistory|" + log + "httpCode: {} | body: {}", ret.getStatusCode(), new Gson().toJson(map));
                return map;
            }
        } catch (HttpStatusCodeException ex) {
            logger.error("getHistory ERROR |" + log + "restTemplate exchange failed " +
                            "| httpstatus : {} | responseBody : {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
            String json = ex.getResponseBodyAsString();

            Map myMap = new Gson().fromJson(json, Map.class);

            map = new HashMap<>();
            map.put("status", myMap.get("status"));
            map.put("message", String.valueOf(myMap.get("message")));
            map.put("result", null);

        } catch (Exception ex) {
            logger.error("getHistory ERROR |" + log + "error : {}", ex.getMessage(), ex);
        }
        return map;
    }


    private Map<String, Object> getToken() {
        String rs = null;
        try {
            String key = "WalletService:Token:Key";

            String log = "getToken";
            Object redisresult = redisService.getRedisUICluster().opsForHash().get(key, "data");
            if (Objects.isNull(redisresult)) {

                String url = timorCfg.get_MOSAN_API_GET_TOKEN();

                logger.info("getToken|START");

                HttpHeaders headers = Test.createHeaders("kakoak-client", "kakoak-secret");
                headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
                headers.set("Connection", "close");

                MultiValueMap<String, String> requestBody = new LinkedMultiValueMap<>();
                requestBody.add("username", "kakoak");
                requestBody.add("password", "b0d7d736a39f0321026432df3ef48424039119ec");
                requestBody.add("grant_type", "password");

                HttpEntity formEntity = new HttpEntity<>(requestBody, headers);

                long start = System.currentTimeMillis();
                ResponseEntity<Map> ret = restTemplate.exchange(url, HttpMethod.POST, formEntity, Map.class);
                long proc = System.currentTimeMillis() - start;
                if (ret.getStatusCode() == HttpStatus.OK) {
                    Map<String, Object> map = ret.getBody();

                    String mapToString = new Gson().toJson(map);
                    redisService.getRedisUICluster().opsForHash().put(key, "data", mapToString);

                    long expires_in = Long.parseLong(String.valueOf(map.get("expires_in")));
                    long timeExpire = expires_in - proc;

                    logger.info("getToken|CallAPI|Expire_in|" + expires_in + "|ExceuteTime|" + proc + "|Expire_redis|" + timeExpire);
                    redisService.getRedisUICluster().expire(key, timeExpire, TimeUnit.MILLISECONDS);
                    logger.info(log + "|END|Token| {}", mapToString);
                    return map;
                } else {
                    logger.error(log + " |END| formEntity : {} | httpCode : {} ", formEntity, ret.getStatusCode());
                }
            } else {
                String redisresultStr = String.valueOf(redisresult);
                Map<String, Object> mapFromString = new HashMap<>();
                ObjectMapper mapper = new ObjectMapper();
                mapFromString = mapper.readValue(redisresultStr, new TypeReference<Map<String, Object>>() {
                });
                logger.info(log + "|END|FromRedis : {}", new Gson().toJson(mapFromString));
                return mapFromString;
            }
        } catch (HttpStatusCodeException ex) {
            logger.error("getToken ERROR |restTemplate exchange failed " +
                            "| httpstatus : {} | responseBody : {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
        } catch (Exception ex) {
            logger.error("getToken ERROR :{}", ex.getMessage(), ex);
        }
        throw new InvalidParameterException("getToken failed");
    }

    public JsonObject getResult(int code, String desc, String message) {
        JsonObject obj = new JsonObject();
        obj.addProperty("code", code);
        obj.addProperty("desc", desc);
        obj.addProperty("message", message);
        return obj;
    }

    public Map<String, Object> getTokenService() {
        try {
            String key = "WalletService:Token:Key";
            logger.info("getTokenService|START");
            String log = "getToken";
            Object redisresult = redisService.getRedisUICluster().opsForHash().get(key, "data");
            logger.info("getTokenService|Redis Result|" + redisresult);
            if (Objects.isNull(redisresult)) {

                String url = timorCfg.get_MOSAN_API_GET_TOKEN();
//                String url = "http://10.226.46.44:8263/merchant/oauth/token";
//                logger.info("getToken|START");

                HttpHeaders headers = Test.createHeaders("kakoak-client", "kakoak-secret");
                headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
                headers.set("Connection", "close");
                logger.info("getTokenService|Call API|Header|" + new Gson().toJson(headers));

                MultiValueMap<String, String> requestBody = new LinkedMultiValueMap<>();
                requestBody.add("username", "kakoak");
                requestBody.add("password", "b0d7d736a39f0321026432df3ef48424039119ec");
                requestBody.add("grant_type", "password");
                logger.info("getTokenService|Call API|RequestBody|" + new Gson().toJson(requestBody));
                HttpEntity formEntity = new HttpEntity<>(requestBody, headers);

                long start = System.currentTimeMillis();
                ResponseEntity<Map> ret = restTemplate.exchange(url, HttpMethod.POST, formEntity, Map.class);
                long proc = System.currentTimeMillis() - start;
                if (ret.getStatusCode() == HttpStatus.OK) {
                    Map<String, Object> map = ret.getBody();

                    String mapToString = new Gson().toJson(map);
                    redisService.getRedisUICluster().opsForHash().put(key, "data", mapToString);
                    long expires_in = Long.parseLong(String.valueOf(map.get("expires_in")));
                    long timeExpire = expires_in - proc;
                    logger.info("getToken|CallAPI|Expire_in|" + expires_in + "|ExceuteTime|" + proc + "|Expire_redis|" + timeExpire);
                    redisService.getRedisUICluster().expire(key, timeExpire, TimeUnit.MILLISECONDS);
                    logger.info(log + ": {}", mapToString);
                    return map;
                } else {
                    logger.error(log + " | formEntity : {} | httpCode : {} ", formEntity, ret.getStatusCode());
                }
            } else {
                String redisresultStr = String.valueOf(redisresult);
                Map<String, Object> mapFromString = new HashMap<>();
                ObjectMapper mapper = new ObjectMapper();
                mapFromString = mapper.readValue(redisresultStr, new TypeReference<Map<String, Object>>() {
                });
                logger.info(log + "FromRedis : {}", new Gson().toJson(mapFromString));
                return mapFromString;
            }
        } catch (HttpStatusCodeException ex) {
            logger.error("getToken ERROR |restTemplate exchange failed " +
                            "| httpstatus : {} | responseBody : {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
        } catch (Exception ex) {
            logger.error("getToken ERROR :{}", ex.getMessage(), ex);
        }
        throw new InvalidParameterException("getToken failed");
    }

//    public List<User> getAllAccount(String date) {
//        List<User> list = new ArrayList<>();
//        try {
//            long start = System.currentTimeMillis();
//            list = usersDao.getActiveUsers(date);
//            long proc = System.currentTimeMillis() - start;
//            logger.info("getAllAccount|Date|" + date + "|ExecuteTime|" + proc);
//        } catch (Exception e) {
//            logger.error("getAllAccount|Date|" + date + "|Exception|" + e.getMessage(), e);
//        }
//        return list;
//    }

    public List<User> getDailyAccount(String date) {
        List<User> list = new ArrayList<>();
        try {
            long start = System.currentTimeMillis();
            list = usersDao.getDailyActiveUsers(date);
            long proc = System.currentTimeMillis() - start;
            logger.info("getAllAccount|Date|" + date + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getDailyAccount|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
        return list;
    }

    public JsonObject paymentStepOne(Map<String, Object> map, String pkgType, String pkgName, String shortCode, String content, String lang) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            // get package price
            String msisdn = (String) map.get("phoneNumber");
            double amount = getPackagePrice(msisdn, pkgName, lang);
            logger.info("paymentStepOne|Msisdn|" + msisdn + "|Package|" + pkgName + "|Amount|" + amount);
            map.put("amount", amount);
//            HttpEntity<Map<String, Object>> request = new HttpEntity<>(map, headers);
//            logger.info("paymentStepOne|Request|" + request);
//            ResponseEntity<String> obj = restTemplate.postForEntity(timorCfg.getDomain_payment_step_one(), request, String.class);
//            logger.info("paymentStepOne|Response|" + new Gson().toJson(obj) + "|" + obj);
//            String obj_string = obj.getBody();
            // call api
            JsonObject json = new Gson().toJsonTree(map).getAsJsonObject();
            String obj_string = calAPIHttp(timorCfg.getDomain_payment_step_one(), json, msisdn);
            JsonObject response = new Gson().fromJson(obj_string, JsonObject.class);
            String responseCode = response.get("responseCode").getAsString();
            if (responseCode.equals("00000")) {
                logger.info("paymentStepOne|Msisdn|" + msisdn + "|Buy Package|" + pkgType + "|" + pkgName + "|" + shortCode + "|" + content);
                String result;
                // dang ky goi
                if (pkgType.equals("1")) {
                    result = registerPackageService.regDataV2(msisdn, pkgName, "1", "0").toString();
//                    logger.info("paymentStepOne|Result|" + result);
                    JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
                    if (jsonObject.has("code")) {
                        String code = jsonObject.get("code").getAsString();
                        logger.info("paymentStepOne|Msisdn|" + msisdn + "|Package|" + pkgName + "|Code|" + code);
                        if (code.equals("200")) {
                            // call api step two
                            map.remove("requestTime");
                            map.remove("transactionDescription");
                            map.remove("language");
                            map.remove("pin");
                            map.remove("otp");
                            JsonObject resultStepOne = response.get("result").getAsJsonObject();
                            long actionId = resultStepOne.get("actionId").getAsLong();
                            long transactionId = resultStepOne.get("transactionId").getAsLong();
                            map.put("transactionId", transactionId);
                            map.put("actionId", actionId);
                            map.put("kakoakStatus", 0);
//                            JsonObject resultStepTwo = paymentStepTwoV2(map);
//                            String message = myTelemorService.getPackageDesc("MESS");
//                            message = message.replace("_PACKAGE_NAME_", pkgName) + myTelemorService.getPackageDesc(pkgName);
//                            registerPackageService.sendOA(msisdn, message);
                            JsonObject jsonObject_stepTwo = new Gson().toJsonTree(map).getAsJsonObject();
                            String resultStepTwo = calAPIHttp(timorCfg.getDomain_payment_step_two(), jsonObject_stepTwo, msisdn);
                            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
                            String logInfo = time + "|" + msisdn + "|REG-PACKAGE|MAIN|" + pkgName;
                            regVasLog.info(logInfo);
                            return new Gson().fromJson(resultStepTwo, JsonObject.class);
                        } else {
                            // refund
                            logger.info("paymentStepOne|Msisdn|" + msisdn + "|Refund");
                            map.put("kakoakStatus", -1);
//                            HttpEntity<Map<String, Object>> request_refund = new HttpEntity<>(map, headers);
//                            String obj_refund = restTemplate.postForEntity(timorCfg.getDomain_payment_step_two(), request_refund, String.class).getBody();
                            // call api
                            JsonObject jsonObject_refund = new Gson().toJsonTree(map).getAsJsonObject();
//                            logger.info("paymentStepOne|Refund|Request|" + jsonObject_refund);
                            String obj_refund = calAPIHttp(timorCfg.getDomain_payment_step_two(), jsonObject_refund, msisdn);
//                            logger.info("paymentStepOne|Refund|Response|" + obj_refund);
                            return new Gson().fromJson(obj_refund, JsonObject.class);
                        }
                    } else {
                        // refund
                        logger.info("paymentStepOne|Msisdn|" + msisdn + "|Refund");
                        map.put("kakoakStatus", -1);
                        HttpEntity<Map<String, Object>> request_refund = new HttpEntity<>(map, headers);
//                        logger.info("paymentStepOne|Refund|Request|" + request);
//                        String obj_refund = restTemplate.postForEntity(timorCfg.getDomain_payment_step_two(), request_refund, String.class).getBody();
                        // call api
                        JsonObject jsonObject_refund = new Gson().toJsonTree(map).getAsJsonObject();
//                        logger.info("paymentStepOne|Refund|Request|" + jsonObject_refund);
                        String obj_refund = calAPIHttp(timorCfg.getDomain_payment_step_two(), jsonObject_refund, msisdn);
//                        logger.info("paymentStepOne|Refund|Response|" + obj_refund);
                        return new Gson().fromJson(obj_refund, JsonObject.class);
                    }
                } else {
                    // mua goi
                    result = registerPackageService.regVTFree(msisdn, pkgName, "0").toString();
//                    logger.info("paymentStepOne|Result|" + result);
                    JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
                    if (jsonObject.has("errCode")) {
                        String code = jsonObject.get("errCode").getAsString();
                        logger.info("logAction|Msisdn|" + msisdn + "|Package|" + pkgName + "|Code|" + code);
                        if (code.equals("0")) { // call api step two
                            map.remove("requestTime");
                            map.remove("transactionDescription");
                            JsonObject resultStepOne = response.get("result").getAsJsonObject();
                            long actionId = resultStepOne.get("actionId").getAsLong();
                            long transactionId = resultStepOne.get("transactionId").getAsLong();
                            map.put("transactionId", transactionId);
                            map.put("actionId", actionId);
                            map.put("kakoakStatus", 0);
                            JsonObject resultStepTwo = paymentStepTwoV2(map);
                            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
                            String logInfo = time + "|" + msisdn + "|REG-PACKAGE|OTHER|" + shortCode + "|" + content;
                            regVasLog.info(logInfo);
                            return new Gson().fromJson(resultStepTwo, JsonObject.class);
                        } else {
                            logger.info("paymentStepOne|Msisdn|" + msisdn + "|Refund");
                            map.put("kakoakStatus", -1);
                            HttpEntity<Map<String, Object>> request_refund = new HttpEntity<>(map, headers);
//                            logger.info("paymentStepOne|Refund|Request|" + request);
//                            String obj_refund = restTemplate.postForEntity(timorCfg.getDomain_payment_step_two(), request_refund, String.class).getBody();
                            // call api
                            JsonObject jsonObject_refund = new Gson().toJsonTree(map).getAsJsonObject();
//                            logger.info("paymentStepOne|Refund|Request|" + jsonObject_refund);
                            String obj_refund = calAPIHttp(timorCfg.getDomain_payment_step_two(), jsonObject_refund, msisdn);
//                            logger.info("paymentStepOne|Refund|Response|" + obj_refund);
                            return new Gson().fromJson(obj_refund, JsonObject.class);
                        }
                    } else {
                        logger.info("paymentStepOne|Msisdn|" + msisdn + "|Refund");
                        map.put("kakoakStatus", -1);
                        HttpEntity<Map<String, Object>> request_refund = new HttpEntity<>(map, headers);
//                        logger.info("paymentStepOne|Refund|Request|" + request);
//                        String obj_refund = restTemplate.postForEntity(timorCfg.getDomain_payment_step_two(), request_refund, String.class).getBody();
                        // call api
                        JsonObject jsonObject_refund = new Gson().toJsonTree(map).getAsJsonObject();
//                        logger.info("paymentStepOne|Refund|Request|" + jsonObject_refund);
                        String obj_refund = calAPIHttp(timorCfg.getDomain_payment_step_two(), jsonObject_refund, msisdn);
//                        logger.info("paymentStepOne|Refund|Response|" + obj_refund);
                        return new Gson().fromJson(obj_refund, JsonObject.class);
                    }
                }
            }
            return new Gson().fromJson(obj_string, JsonObject.class);
        } catch (Exception e) {
            logger.error("paymentStepOne|Data|" + map + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public double getPackagePrice(String msisdn, String pkgName, String lang) {
        try {
            String result = myTelemorService.getVasInfo(msisdn, pkgName, lang);
            JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
            if (jsonObject.has("data")) {
                JsonObject vasPck = jsonObject.get("data").getAsJsonObject();
//                logger.info("getPackagePrice|vasPck|" + vasPck);
                String fee = vasPck.get("fee").getAsString();
                logger.info("getPackagePrice|Msisdn|" + msisdn + "|Pkg|" + pkgName + "|Fee|" + fee);
                return Double.parseDouble(fee);
            }
        } catch (Exception e) {
            logger.error("getPackagePrice|Msisdn|" + msisdn + "|Package|" + pkgName + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
        }
        return 0.0;
    }

    public JsonObject paymentStepTwo(Map<String, Object> map, String pkgType, String pkgName, String shortCode, String content, String lang) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(map, headers);
            logger.info("paymentStepTwo|Request|" + request);
            String obj = restTemplate.postForEntity(timorCfg.getDomain_payment_step_two(), request, String.class).getBody();
            logger.info("paymentStepTwo|Response|" + obj);
            JsonObject response = new Gson().fromJson(obj, JsonObject.class);
            String responseCode = response.get("responseCode").getAsString();
            logger.info("responseCode|" + responseCode);
            String msisdn = String.valueOf(map.get("phoneNumber"));
            if (responseCode.equals("00000")) {
                logger.info("paymentStepTwo|Buy Package|Msisdn|" + msisdn + "|" + pkgType + "|" + pkgName + "|" + shortCode + "|" + content);
                String result;
                // dang ky goi
//                if (pkgType.equals("1")) {
//                    if (!configuration4Timor.get_LIST_PACKAGE_NAME_NEW_SELFCARE().contains(pkgName)) {
//                        // khac cac goi
//                        result = myTelemorService.regVasV2(msisdn,
//                                pkgType, pkgName, "channel", "actionType", lang);
//                    } else {
//                        result = myTelemorService.regVasV2Test(msisdn,
//                                pkgType, pkgName, "channel", "actionType", lang);
//                    }
//                    JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
//                    if (jsonObject.has("code")) {
//                        String code = jsonObject.get("code").getAsString();
//                        logger.info("logAction|REG_VAS|SUCCESS|" + msisdn + "|Code|" + code);
//                        if (code.equals("200")) {
//                            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
//                            String logInfo = time + "|" + msisdn + "|REG-PACKAGE|MAIN|" + pkgName;
//                            regVasLog.info(logInfo);
//                        } else {
//                            // refund
//                            logger.info("paymentStepTwo|Msisdn|" + msisdn + "|Refund");
//                            map.put("kakoakStatus", -1);
//                            HttpEntity<Map<String, Object>> request_refund = new HttpEntity<>(map, headers);
//                            logger.info("paymentStepTwo|Refund|Request|" + request);
//                            String obj_refund = restTemplate.postForEntity(timorCfg.getDomain_payment_step_two(), request_refund, String.class).getBody();
//                            logger.info("paymentStepTwo|Refund|Response|" + obj_refund);
//                            return new Gson().fromJson(obj_refund, JsonObject.class);
//                        }
//                    }
//                } else {
//                    if (!buyPackageVas(msisdn, shortCode, content, lang)) {
//                        logger.info("paymentStepTwo|Msisdn|" + msisdn + "|Refund");
//                        map.put("kakoakStatus", -1);
//                        HttpEntity<Map<String, Object>> request_refund = new HttpEntity<>(map, headers);
//                        logger.info("paymentStepTwo|Refund|Request|" + request);
//                        String obj_refund = restTemplate.postForEntity(timorCfg.getDomain_payment_step_two(), request_refund, String.class).getBody();
//                        logger.info("paymentStepTwo|Refund|Response|" + obj_refund);
//                        return new Gson().fromJson(obj_refund, JsonObject.class);
//                    }
//                }
            }
            if (response.has("responseDescription")) {
                if (response.has("description")) {
                    String responseDes = response.get("description").getAsString();
                    response.addProperty("responseDescription", responseDes);
                }
            }
            return response;
        } catch (Exception e) {
            logger.error("paymentStepTwo|Data|" + map + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    private boolean buyPackageVas(String msisdn, String shortCode, String content, String language) {
        try {
            long start = System.currentTimeMillis();
            String result = myTelemorService.registerMps(msisdn, shortCode, content, language);
            BuyPack buyPack = new BuyPack();
            buyPack.setMsisdn(msisdn);
            buyPack.setDate(new Date());
            dailyQuestCollection.insertBuyPack(buyPack);
            long proc = (System.currentTimeMillis() - start);
            logger.info("REGISTER_MPS|SUCCESS|" + msisdn + "|ExecuteTime|" + proc);

            // write log action
            logger.info("REGISTER_MPS|RESULT|" + result);
            JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
            if (jsonObject.has("code")) {
                int errorCode = jsonObject.get("code").getAsInt();
                if (errorCode == 200) {
                    String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
                    String logInfo = time + "|" + msisdn + "|REG-PACKAGE|OTHER|" + shortCode + "|" + content;
                    regVasLog.info(logInfo);
                    return true;
                } else {
                    return false;
                }
            }
        } catch (Exception e) {
            logger.error("buyPackageVas|Msisdn|" + msisdn + "|ShortCode|" + shortCode + "|Content|" + content + "|Exception|" + e.getMessage(), e);
        }
        return false;
    }

    public JsonObject sendOtpV2(String msisdn, String roleId) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> map = new HashMap<>();
            map.put("msisdn", checkMsisdn(msisdn));
            map.put("roleId", roleId);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(map, headers);
            logger.info("sendOtpV2|Msisdn|" + msisdn + "|Request|" + request);
            String obj = restTemplate.postForEntity(timorCfg.getDomain_payment_send_otp(), request, String.class).getBody();
            logger.info("sendOtpV2|Msisdn|" + msisdn + "|Response|" + obj);
            return new Gson().fromJson(obj, JsonObject.class);
        } catch (Exception e) {
            logger.error("sendOtpV2|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return new JsonObject();
    }

    public JsonObject paymentStepTwoV2(Map<String, Object> map) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(map, headers);
            logger.info("paymentStepTwoV2|Request|" + request);
            String obj = restTemplate.postForEntity(timorCfg.getDomain_payment_step_two(), request, String.class).getBody();
            logger.info("paymentStepTwoV2|Response|" + obj);
            JsonObject response = new Gson().fromJson(obj, JsonObject.class);
            return response;
        } catch (Exception e) {
            logger.error("paymentStepTwoV2|Data|" + map + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public String regPackageTest(JsonObject jsonObject, String pkgName, String lang) {
        String result = "";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            // get package price
            double amount = getPackagePrice((String) jsonObject.get("phoneNumber").getAsString(), pkgName, lang);
            logger.info("regPackageTest|Package|" + pkgName + "|Amount|" + amount);
//            map.put("amount", amount);
            jsonObject.addProperty("amount", amount);
//            HttpEntity<Map<String, Object>> request = new HttpEntity<>(map, headers);
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);

            logger.info("regPackageTest|Request|" + jsonObject);
            logger.info("regPackageTest|Domain|" + timorCfg.getDomain_payment_step_one());
            logger.info("regPackageTest|Rest|" + restTemplate);
//            ResponseEntity<String> obj = restTemplate.postForEntity(timorCfg.getDomain_payment_step_one(), entity, String.class);
            result = calAPIHttp(timorCfg.getDomain_payment_step_one(), jsonObject, "Test");
            logger.info("regPackageTest|Response|" + result);

            logger.info("regPackageTest|Response|" + result);
        } catch (Exception e) {
            logger.error("regPackageTest|Msisdn|" + jsonObject.get("phoneNumber").getAsString() + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    private String calAPIHttp(String url, Object object, String msisdn) {
        String response = "";
        String bodyRequest = "";
        PostMethod postMethod = null;
        logger.info("paymentStepOne|Msisdn|" + msisdn + "|Url|" + url + "|START");
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            bodyRequest = new Gson().toJson(object);
            logger.info("paymentStepOne|Msisdn|" + msisdn + "|jsonRequest|" + bodyRequest);

            StringRequestEntity requestEntity = new StringRequestEntity(bodyRequest, "application/json", "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);

            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }
            logger.info("paymentStepOne|Msisdn|" + msisdn + "|jsonResponse|" + response);
        } catch (Exception ex) {
            logger.error(bodyRequest + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
            response = "{}";
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        return response;
    }

    public static void main(String[] args) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("code", 200);
        System.out.println(jsonObject.get("code").getAsString() + "---------");
    }
}

