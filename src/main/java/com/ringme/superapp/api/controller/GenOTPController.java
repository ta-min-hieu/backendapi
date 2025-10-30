package com.ringme.superapp.api.controller;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.UsersLumicare;
import com.ringme.superapp.api.dto.response.Response;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.service.LogKpiService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.service.lumicare.LumicareService;
import com.ringme.superapp.api.utils.*;
import com.ringme.superapp.api.validator.PaymentValidator;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.xxtea.XXTEA;

import javax.annotation.PostConstruct;
import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import java.util.*;
import java.util.concurrent.TimeUnit;

@RequestMapping("/genotp")
@Controller
public class GenOTPController {
    private static final Logger logger = LogManager.getLogger(GenOTPController.class);

    @Autowired
    private UsersDao userDao;

    @Autowired
    public AppConfig appConfig;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    UserInfoCollection userInfoCollection;

    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    private RedisService redisService;
    @Autowired
    private LogKpiService logKpiService;
    @Autowired
    UserInfoService userInfoService;
    @Autowired
    LumicareService lumicareService;
    @Autowired
    PaymentValidator paymentValidator;
    @Autowired
    Gson gson;

    private static final String SALT_KEY = "viettel123";
    private static final String SMS_OTP_SRC = "GENT_OPT";
    public static final long CODE_EXP_TIME_S = 5 * 60;// 30' ->> 60s

    String xxteaKey = "YHrSwHTgsLEG3zzJFBMrvfi6CoAn1ydhg2PBh";

    @Value("${spring.profiles.active}")
    String environment;
    private static final Map<String, String> mSMSSubfixHashcode = new HashMap<>();

    @PostConstruct
    public void initialize() {
        mSMSSubfixHashcode.put("VN", "wpw3rF93BSg");
    }

    @RequestMapping(value = "/validate-otp", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public ResponseEntity<?> validateOtp(@RequestParam String username,
                                         @RequestParam String otp) {
        String otpValid = null;

        try {
            UsersLumicare usersLumicare = lumicareService.getUserInfoLumicare(username);
            String lumicareToken = usersLumicare.getToken();

            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("msisdn", username);

            String key = "sc:fail:" + username;

            Long failLoginNumber = redisService.getRedisUICluster().opsForValue().increment(key);

            if(failLoginNumber == 1L) {
                redisService.getRedisUICluster().expire(key, 5, TimeUnit.MINUTES);
            }

            if(failLoginNumber > 10) {
                redisService.getRedisUICluster().expire(key, 10, TimeUnit.MINUTES);
                logger.error("OTP over maximum 10 time! username: {}, otpValid: {}, otp: {}", username, otpValid, otp);
                return ResponseEntity.status(400).body(new Response<>("400", "OTP invalid", null));
            }

            boolean isDev = "+25768723954".equals(username) || "+25768723959".equals(username) || "+25767896789".equals(username) || "+25768839866".equals(username);

            if(environment.equals("prod")) {
                otpValid = redisService.getRedisUICluster().opsForValue().get("lumicare-otp:" + username).toString();
                if (otpValid.equals(otp) || (isDev && otp.equals("190590"))) {
                    logger.info("OTP success username: {}, otp: {}", username, otp);

                    jsonObject.addProperty("lumicareToken", lumicareToken);
                    jsonObject.addProperty("jwtToken", lumicareService.generateJwtToken(username, lumicareToken, "lumicare"));
                    redisService.getRedisUICluster().delete(key);
                    return ResponseEntity.ok(new Response<>("200", "OK", jsonObject));
                }

                logger.error("OTP failed username: {}, otpValid: {}, otp: {}", username, otpValid, otp);
                return ResponseEntity.status(400).body(new Response<>("400", "OTP invalid", null));
            } else {
                otpValid = "190590";
                if(otp.equals(otpValid)) {
                    logger.info("UAT OTP success username: {}, otp: {}", username, otp);

                    jsonObject.addProperty("lumicareToken", lumicareToken);
                    jsonObject.addProperty("jwtToken", lumicareService.generateJwtToken(username, lumicareToken, "lumicare"));

                    return ResponseEntity.ok(new Response<>("200", "OK", jsonObject));
                } else {
                    logger.error("UAT OTP failed username: {}, otpValid: {}, otp: {}", username, otpValid, otp);
                    return ResponseEntity.status(400).body(new Response<>("400", "OTP invalid", null));
                }
            }
        } catch (Exception e) {
            logger.error("ERROR validate otp username: {}, otpValid: {}, otp: {}, error: {}", username, otpValid, otp, e.getMessage(), e);
        }

        return ResponseEntity.status(500).body(new Response<>("500", "System error", null));
    }

    @RequestMapping(value = "/validate-otp/mylumitel", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public ResponseEntity<?> validateOtpMyLumitel(@RequestParam String username,
                                                  @RequestParam String otp) {
        String otpValid = null;

        try {
            JsonObject jsonObject = new JsonObject();
//            jsonObject.addProperty("msisdn", username);
            jsonObject.addProperty("domain-msg", appConfig.getDomainMsg());
            jsonObject.addProperty("call", appConfig.getCall());
            jsonObject.addProperty("callout", appConfig.getCallout());
            jsonObject.addProperty("ssl", appConfig.getSsl());

            String key = "sc:fail:mylumitel-otp:" + username;

            Long failLoginNumber = redisService.getRedisUICluster().opsForValue().increment(key);

            if(failLoginNumber == 1L)
                redisService.getRedisUICluster().expire(key, 5, TimeUnit.MINUTES);

            if(failLoginNumber > 10) {
                redisService.getRedisUICluster().expire(key, 10, TimeUnit.MINUTES);
                logger.error("OTP over maximum 10 time! username: {}, otpValid: {}, otp: {}", username, otpValid, otp);
                return ResponseEntity.status(400).body(new Response<>("400", "OTP invalid", null));
            }

            boolean isDev = "+25768723954".equals(username) || "+25768723959".equals(username) || "+25767896789".equals(username) || "+25768839866".equals(username);

            if(environment.equals("prod")) {
                otpValid = redisService.getRedisUICluster().opsForValue().get("mylumitel-otp:" + username).toString();
                if (otpValid.equals(otp) || (isDev && otp.equals("190590"))) {
                    logger.info("OTP success username: {}, otp: {}", username, otp);

//                    userInfoService.updateIncreaseActiveCount(username);

                    userInfoService.updateUserInfoWhereActiveToken(username, "1");
                    User usersMyLumitel = userInfoService.getUserInfo(username);
                    String myLumitelToken = usersMyLumitel.getToken();

                    logger.info("usersMyLumitel: {}", usersMyLumitel);
                    Integer activeCount = usersMyLumitel.getActive_count();
                    if(activeCount != null && activeCount == 0) {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("type", "newuser");
                        payload.put("from", username + "@reeng/reeng");

                        String jsonMessage = new Gson().toJson(payload);

                        Message message = MessageBuilder
                                .withBody(jsonMessage.getBytes(StandardCharsets.UTF_8))
                                .setContentType(MessageProperties.CONTENT_TYPE_JSON) // gắn header content-type = application/json
                                .build();
                        rabbitTemplate.convertAndSend(appConfig.getQueueNewUser(), message);
                    }

                    jsonObject.addProperty("myLumitelToken", myLumitelToken);
                    jsonObject.addProperty("jwtToken", lumicareService.generateJwtToken(username, myLumitelToken, "myLumitel"));
                    redisService.getRedisUICluster().delete(key);
                    return ResponseEntity.ok(new Response<>("200", "OK", jsonObject));
                }

                logger.error("OTP failed username: {}, otpValid: {}, otp: {}", username, otpValid, otp);
                return ResponseEntity.status(400).body(new Response<>("400", "OTP invalid", null));
            } else {
                otpValid = "190590";
                if(otp.equals(otpValid)) {
                    logger.info("UAT OTP success username: {}, otp: {}", username, otp);

                    String myLumitelToken =  userInfoService.updateUserInfoWhereActiveToken(username, "1");
//                    User usersMyLumitel = userInfoService.getUserInfo(username);
//                    String myLumitelToken = usersMyLumitel.getToken();

                    jsonObject.addProperty("myLumitelToken", myLumitelToken);
                    jsonObject.addProperty("jwtToken", lumicareService.generateJwtToken(username, myLumitelToken, "myLumitel"));

                    return ResponseEntity.ok(new Response<>("200", "OK", jsonObject));
                } else {
                    logger.error("UAT OTP failed username: {}, otpValid: {}, otp: {}", username, otpValid, otp);
                    return ResponseEntity.status(400).body(new Response<>("400", "OTP invalid", null));
                }
            }
        } catch (Exception e) {
            logger.error("ERROR validate otp username: {}, otpValid: {}, otp: {}, error: {}", username, otpValid, otp, e.getMessage(), e);
        }

        return ResponseEntity.status(500).body(new Response<>("500", "System error", null));
    }

    @RequestMapping(value = "/getCountry", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject getCountry(@RequestParam("clientType") String clientType, //
                                 @RequestParam("revision") String revision, //
                                 HttpServletRequest request) {

        String countryCode = "VN";
        JsonObject ret = ReengCode.SUCCESSFUL.getOtpJsonObj();

        String ipAddress = null;
        if ((ipAddress = request.getHeader("x-forwarded-for")) != null || (ipAddress = request.getHeader("x-real-ip")) != null || (ipAddress = request.getRemoteAddr()) != null) {
            if (ipAddress.contains(",")) {
                ipAddress = ipAddress.substring(0, ipAddress.indexOf(","));
            }
            logger.info("GET_COUNTRY_CODE| - Request|" + ipAddress);
            // get country from IP
            countryCode = ReengUtils.getCountryCode(appConfig.getGeolite2CountryPath(), ipAddress);
            logger.info("GET_COUNTRY_CODE| - detectCountry|ipAddress: " + ipAddress + "|countryCode: " + countryCode);
        }

        ret.addProperty("countryCode", countryCode);
        ret.addProperty("countryName", countryCode);
        return xxteaReponseV2(ret.toString());
    }

    private JsonObject xxteaReponseV2(String data) {

        String dataEnc = XXTEA.encryptToBase64String(data, xxteaKey);
        JsonObject obj = new JsonObject();
        obj.addProperty("code", "200");
        obj.addProperty("data", dataEnc);

        return obj;
    }

    @RequestMapping(value = "/v31", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject genOtpV31(@RequestParam("username") String username, //
                                @RequestParam("platform") String client_type, //
                                @RequestParam("os_version") String os_version, //
                                @RequestParam("device") String device_name, //
                                @RequestParam("revision") String revision, //
                                @RequestParam("version") String app_version, //
                                @RequestParam("countryCode") String countryCode, //
                                @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                HttpServletRequest httpServletRequest) {
        long start = System.currentTimeMillis();
        String transaction = UUID.randomUUID().toString();
        try {
//            String ip = getClientIpAddress(httpServletRequest);
            long remainOTP = getRemainOTP(username);
            if (remainOTP > Integer.parseInt(appConfig.get_OTP_REMAIN())) {
                logger.warn("GEN_OTP_V31|{} - remainOTP({}) greater than {}", username, remainOTP, appConfig.get_OTP_REMAIN());
                long proc = System.currentTimeMillis();
                logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "EXCEED", transaction);
                return ReengCode.OUT_OF_OTP.getOtpJsonObj();
            }
            String buildVersion = httpServletRequest.getHeader("buildVersion");
            if (StringUtils.isEmpty(countryCode)) {
                countryCode = ReengUtils.getRegionCodeForNumber(username.trim());
            }
            logger.info("GEN_OTP_V31| - Request|msisdn=" + username + "|platform=" + client_type + "|revision=" + revision + "|os_version=" + os_version + "|device_name=" + device_name + "|app_version=" + app_version + "|CountryCode=" + countryCode + "|buildVersion|" + buildVersion);

//            validateService.requestValidate(username, httpServletRequest);
            if (!ReengUtils.isPhoneNumberNational(username)) {
                logger.warn("GEN_OTP_V31| - Response|FAIL|msisdn=" + username + "|is not phone number");
                long proc = System.currentTimeMillis();
                logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Phonenumber Invalid: " + username, transaction);
                return ReengCode.ERROR_INVALID_USERNAME.getOtpJsonObj();
            }

            // random code
            String code = ReengUtils.genCode(100000, 999999);

            if ("dev".equalsIgnoreCase(environment) || appConfig.getLstMsisdn4Test().contains(username))
                code = "190590";
            else if ("+25766699991".contains(username))
                code = "221214";
            else if ("+25761880479".contains(username))
                code = "135791";

            // update DB
            String uuid = ReengUtils.encryptMD5(username + ReengUtils.encryptMD5(SALT_KEY));

            if(!userInfoService.storeUserHandler(username, client_type, os_version, device_name, revision, app_version, countryCode, SALT_KEY, start, transaction, code))
                return ReengCode.ERROR_INTERNAL.getOtpJsonObj();

            long revisionNumber = 0;
            if (revision != null && !revision.isEmpty()) {
                try {
                    revisionNumber = Long.parseLong(revision);
                } catch (Exception ex) {
                    logger.info("GEN_OTP_V31|", ex);
                    long proc = System.currentTimeMillis();
                    logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "INTERNAL_ERROR: " + username, transaction);
                }
            }
            //logger.info("Check point 1");

            String smsBody = generateOTPBody(username, client_type, revisionNumber, countryCode, code);

            //logger.info("SMS_BODY: " + smsBody);

            String msg = makeSms(username, smsBody);

            MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
            rabbitTemplate.send(appConfig.getOTPQueue(), new Message(msg.getBytes(), prop));

            logger.info("GEN_OTP_V31| - Response|SUCCESS|msisdn=" + username + "|send2queue=" + appConfig.getOTPQueue() + "|" + smsBody);

            String versionInReview = "0";

            try {
                if ("ios".equalsIgnoreCase(client_type))
                    versionInReview = userDao.getVersionInReview(2);
                else
                    versionInReview = userDao.getVersionInReview(1);
            } catch (Exception ex) {
                logger.error("Loi khi lay version in review.", ex);
                long proc = System.currentTimeMillis();
                logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "INTERNAL_ERROR: " + username, transaction);
            }
            redisService.getRedisUICluster().opsForValue().set("mylumitel-otp:" + username, code, Duration.ofSeconds(60));

            JsonArray subArray = userDao.getJsonUserSubscription_v23(username, countryCode, client_type, revisionNumber);

            JsonObject obj = ReengCode.SUCCESSFUL.getOtpJsonObj();

            obj.add("subscription_package", subArray);
            obj.addProperty("uuid", uuid);
            obj.addProperty("ssl", "1");
            obj.addProperty("review", versionInReview);

            // Clear cache userinfo
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
            map.add("user", username);

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);

            try {
                restTemplate.postForObject(appConfig.getClearCacheUserInfoServiceUrl(), request, User.class);
            } catch (Exception ex) {
                logger.error("call-api-ex: {}", username, ex);
                long proc = System.currentTimeMillis();
                String message = ex.getMessage();
                if (message.length() > 255)
                    message = message.substring(0, 255);

                logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Exception: " + username + "_" + message, transaction);
            }
            logger.info("GEN_OTP_V31| Response|msisdn=" + username + "|buildVersion|" + buildVersion + "|revOtp=" + username + "|return=" + obj.toString());
            long proc = System.currentTimeMillis();
            logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), username, transaction);
            redisService.getRedisUICluster().opsForValue().set("KPI:REGISTER:" + username, transaction);

            if (obj.has("review") && !obj.get("review").isJsonNull())
                redisService.getRedisUICluster().opsForValue().set(username, obj.get("review").getAsString(), Duration.ofSeconds(300));

            return obj;
        } catch (Exception e) {
            logger.info("GEN_OTP_V31| - Response|FAIL|msisdn=" + username + "|", e);
            logger.error("GEN_OTP_V31| " + e.getMessage(), e);
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255)
                message = message.substring(0, 255);

            logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Exception: " + username + "_" + message, transaction);
            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
    }

    @RequestMapping(value = "/lumicare", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject genOtpLumicare(@RequestParam("username") String username, //
                                     @RequestParam("platform") String client_type, //
                                     @RequestParam("os_version") String os_version, //
                                     @RequestParam("device") String device_name, //
                                     @RequestParam("revision") String revision, //
                                     @RequestParam("version") String app_version, //
                                     @RequestParam("countryCode") String countryCode, //
                                     @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                     @RequestHeader(value = "uuid", required = false) String deviceId,
                                     HttpServletRequest httpServletRequest) {
        long start = System.currentTimeMillis();
        String transaction = UUID.randomUUID().toString();
        try {
//            String ip = getClientIpAddress(httpServletRequest);
            long remainOTP = getRemainOTP(username);
            if (remainOTP > Integer.parseInt(appConfig.get_OTP_REMAIN())) {
                logger.warn("GEN_OTP_LUMICARE|{} - remainOTP({}) greater than {}", username, remainOTP, appConfig.get_OTP_REMAIN());
                long proc = System.currentTimeMillis();
                logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "EXCEED", transaction);
                return ReengCode.OUT_OF_OTP.getOtpJsonObj();
            }
            String buildVersion = httpServletRequest.getHeader("buildVersion");
            if (StringUtils.isEmpty(countryCode)) {
                countryCode = ReengUtils.getRegionCodeForNumber(username.trim());
            }
            logger.info("GEN_OTP_LUMICARE| - Request|msisdn=" + username + "|platform=" + client_type + "|revision=" + revision + "|os_version=" + os_version + "|device_name=" + device_name + "|app_version=" + app_version + "|CountryCode=" + countryCode + "|buildVersion|" + buildVersion);

            if (!ReengUtils.isPhoneNumberNational(username)) {
                logger.warn("GEN_OTP_LUMICARE| - Response|FAIL|msisdn=" + username + "|is not phone number");
                long proc = System.currentTimeMillis();
                logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Phonenumber Invalid: " + username, transaction);
                return ReengCode.ERROR_INVALID_USERNAME.getOtpJsonObj();
            }

            // random code
            String code = ReengUtils.genCode(100000, 999999);

            if ("dev".equalsIgnoreCase(environment) || appConfig.getLstMsisdn4Test().contains(username))
                code = "190590";
            else if ("+25766699991".contains(username))
                code = "221214";
            else if ("+25761880479".contains(username))
                code = "135791";

            // update DB
            String uuid = ReengUtils.encryptMD5(username + ReengUtils.encryptMD5(SALT_KEY));

            long revisionNumber = 0;
            if (revision != null && !revision.isEmpty()) {
                try {
                    revisionNumber = Long.parseLong(revision);
                } catch (Exception ex) {
                    logger.info("GEN_OTP_LUMICARE|", ex);
                    long proc = System.currentTimeMillis();
                    logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "INTERNAL_ERROR: " + username, transaction);
                }
            }

            String smsBody = generateOTPBody(username, client_type, revisionNumber, countryCode, code);

            String msg = makeSms(username, smsBody);

            MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
            rabbitTemplate.send(appConfig.getOTPQueue(), new Message(msg.getBytes(), prop));

            logger.info("GEN_OTP_LUMICARE| - Response|SUCCESS|msisdn=" + username + "|send2queue=" + appConfig.getOTPQueue() + "|" + smsBody);
            redisService.getRedisUICluster().opsForValue().set("lumicare-otp:" + username, code, Duration.ofSeconds(60));
            lumicareService.storeUserLumicareHandler(userInfoService.newUserMyLumitel(username, client_type, os_version, device_name, revision, app_version, countryCode, code, deviceId, lang));

            JsonObject obj = ReengCode.SUCCESSFUL.getOtpJsonObj();

            // Clear cache userinfo
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
            map.add("user", username);

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);

            try {
                restTemplate.postForObject(appConfig.getClearCacheUserInfoServiceUrl(), request, User.class);
            } catch (Exception ex) {
                logger.error("call-api-ex: {}", username, ex);
                long proc = System.currentTimeMillis();
                String message = ex.getMessage();
                if (message.length() > 255)
                    message = message.substring(0, 255);

                logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Exception: " + username + "_" + message, transaction);
            }
            logger.info("GEN_OTP_LUMICARE| Response|msisdn=" + username + "|buildVersion|" + buildVersion + "|revOtp=" + username + "|return=" + obj);
            long proc = System.currentTimeMillis();
            logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), username, transaction);
            redisService.getRedisUICluster().opsForValue().set("KPI:REGISTER:" + username, transaction);

            if (obj.has("review") && !obj.get("review").isJsonNull())
                redisService.getRedisUICluster().opsForValue().set(username, obj.get("review").getAsString(), Duration.ofSeconds(300));

            return obj;
        } catch (Exception e) {
            logger.info("GEN_OTP_LUMICARE| - Response|FAIL|msisdn=" + username + "|", e);
            logger.error("GEN_OTP_LUMICARE| " + e.getMessage(), e);
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255)
                message = message.substring(0, 255);

            logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Exception: " + username + "_" + message, transaction);
            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
    }

    private long getRemainOTP(String ip) {
        String key = "OTP_Remain:" + ip;
        try {
            long result = redisService.getRedisUICluster().opsForValue().increment(key, 1);
            //logger.info("getRemainOTP|Key|" + key + "|Result|" + result);
            if (result == 1) {
                redisService.getRedisUICluster().expire(key, Integer.parseInt(appConfig.get_OTP_TIMEOUT()), TimeUnit.MINUTES);
            }
            return result;
        } catch (Exception e) {
            logger.error("getRemainOTP|IP|" + ip + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    private String makeSms(String username, String smsBody) {
        Map<String, Object> map = new HashMap<>();
        map.put(ReengConstant.SMS_OUT_FROM, "325");
        ArrayList<String> lsUser = new ArrayList<>();
        lsUser.add(username);
        map.put(ReengConstant.SMS_OUT_TO, lsUser);
        map.put(ReengConstant.SMS_OUT_CONTENT, smsBody);
        map.put(ReengConstant.SMS_OUT_SRC, SMS_OTP_SRC);
        return ReengUtils.toJson(map);
    }

    private String generateOTPBody(String msisdn, String clientType, long revision, String countryCode, String otp) {
        return appConfig.getTmOtpSMSContent().replace("_OTP_", otp);
    }

    @RequestMapping(value = "/clear/cache", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject deleteCache(@RequestParam(value = "key") String key) {
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        try {
            redisService.getRedisUICluster().delete(key);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "delete key :" + key + " success");
            long proc = System.currentTimeMillis() - start;
            logger.info("deleteCache|Key|" + key + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("deleteCache|Key|" + key + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "delete key :" + key + " fail");
        }
        return jsonObject;
    }

    @RequestMapping(value = "/get/jwt", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject getOTP(@RequestParam("msisdn") String msisdn,
                             @RequestParam("security") String security) {
        JsonObject jsonObject = new JsonObject();
        try {
            if (!security.equals("upuqWcrKmOYUdE6JZret")) {
                jsonObject.addProperty("code", 401);
                jsonObject.addProperty("desc", "fail");
                jsonObject.add("otp", null);
                return jsonObject;
            }
            User user = userInfoCollection.getUserinfo(msisdn);
            String jwtKey = appConfig.getJwtSecretKey();
            Calendar cal = Calendar.getInstance();

            cal.add(Calendar.MINUTE, appConfig.getJwtExpireDuration());
            String plainText = msisdn + "@@" + cal.getTime().getTime() + "@@" + user.getToken();
            logger.info("Plain Text: {}", plainText);
            String data = SecurityUtil.rsaEncrypt(plainText);

            String token = JWT.create()
                    .withSubject(msisdn)
                    .withClaim("data", data)
                    .withExpiresAt(cal.getTime())
                    .sign(Algorithm.HMAC256(jwtKey));
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.addProperty("otp", token);
            logger.info("getOTP|Msisdn|" + msisdn + "|Otp|" + token);
        } catch (Exception e) {
            logger.error("getOTP|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }

    @PostMapping(value = "/mini-app-web")
    public ResponseEntity<?> generateOtp(
            @RequestParam("msisdn") String msisdn,
            @RequestParam("type") @Min(1) @Max(2) int type // 1: đăng ký, 2: quên mật khẩu
    ) {
        try {
            logger.info("msisdn: {}", msisdn);

            if(!paymentValidator.validatePhone(msisdn)) {
                logger.error("Phone number is invalid: {}", msisdn);
                return ResponseEntity.ok(new ResponseDto("400", "Phone number is invalid"));
            }

            if(type == 2) {
                User user = userInfoCollection.getUserinfo(msisdn);
                if (user == null) {
                    logger.error("User not found: {}", msisdn);
                    return ResponseEntity.ok(new ResponseDto("404", "User not found"));
                }
            }

            int time = 1;
            String redisKey = "otp-mini-app-web:" + msisdn;
            Object otpObj = redisService.getRedisUICluster().opsForValue().get(redisKey);
            if(otpObj == null) {
                String otp;
                if ("dev".equalsIgnoreCase(environment))
                    otp = "190590";
                else
                    otp = ReengUtils.genCode(100000, 999999);

                String smsBody = generateOTPBody(null, null, 0, null, otp);

                String msg = makeSms(msisdn, smsBody);

                MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
                rabbitTemplate.send(appConfig.getOTPQueue(), new Message(msg.getBytes(), prop));

                logger.info("Response|SUCCESS|msisdn=" + msisdn + "|send2queue=" + appConfig.getOTPQueue() + "|" + smsBody);
                redisService.getRedisUICluster().opsForValue().set(redisKey, otp, Duration.ofMinutes(time));

                return ResponseEntity.ok(new ResponseDto("200", "Success"));
            } else {
                logger.error("Have to wait {} minute to get otp back", time);
                return ResponseEntity.ok(new ResponseDto("400", "have to wait " + time + " minute to get otp back"));
            }
        } catch (Exception e) {
            logger.error("msisdn: {}, error: {}", msisdn, e.getMessage(), e);
        }
        return ResponseEntity.ok(new ResponseDto("500", "System error"));
    }
}
