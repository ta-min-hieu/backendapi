package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.Users_Login;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.LoginService;
import com.ringme.superapp.api.service.MyTelemorService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.ReengConstant;
import com.ringme.superapp.api.utils.ReengUtils;

import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/login/v1")
@Log4j2
public class LoginController {
    @Autowired
    private LoginService loginService;
    @Autowired
    private AuthenticationService authService;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    public AppConfig appConfig;
    @Autowired
    private RedisService redisService;
    @Autowired
    private MyTelemorService myTelemorService;
    private static final String SMS_OTP_SRC = "GENT_OPT";

    @RequestMapping(value = "/register", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject registerPassword(@RequestParam(value = "username", required = true) String username,
                                   @RequestParam(value = "password", required = true) String password,
                                   @RequestParam(required = false, value = "language", defaultValue = "rn") String language,
                                   @RequestParam(required = false, value = "timestamp", defaultValue = "") Long timestamp,
                                   @RequestParam(required = false, value = "security", defaultValue = "") String security,
                                   @RequestParam(required = false, value = "clientType") String clientType,
                                   @RequestParam(required = false, value = "revision") String revision,
                                   HttpServletRequest request
    ) {
        JsonObject jsonObject = new JsonObject();
        String LOG_NAME = "registerPassword";
        long start = System.currentTimeMillis();

        try {
            log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|Lang|" + language + "|Timestamp|" + timestamp + "|Security|" + security + "|ClientType|" + clientType + "|Revision|" + revision);
            // check authen
            if (StringUtils.isNotEmpty(security)) {
                if (!checkAuthen(appConfig.getAPI_KEY, username, language, timestamp, clientType, revision, security)) {
                    jsonObject.addProperty("code", 407);
                    jsonObject.addProperty("message", "Check Authentication fail");
                    return jsonObject;
                }
            }

            // check format username
            if (!ReengUtils.isPhoneNumberNational(username)) {
                log.info(LOG_NAME + "|Username|" + username + "|Invalid hone number");
                jsonObject.addProperty("code", 401);
                jsonObject.addProperty("message", "Invalid phone number");
                return jsonObject;
            }
            // check username exist
            if (loginService.isPhoneNumberExist(username)) {
                log.info(LOG_NAME + "|Username|" + username + "|Account existed");
                jsonObject.addProperty("code", 402);
                jsonObject.addProperty("message", "Account existed");
                return jsonObject;
            }
            loginService.registerPassword(username, password);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "Register success");
            long proc = System.currentTimeMillis() - start;
            log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Register fail");
        }
        return jsonObject;
    }

    private boolean checkAuthen(String ringme, String username, String language, Long timestamp, String clientType, String revision, String security) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            String paramCheck = username + language + timestamp + clientType + revision + ringme;
            byte[] encodedhash = digest.digest(
                    paramCheck.getBytes(StandardCharsets.UTF_8));
            String encode_String = bytesToHex(encodedhash);
            if (security.equals(encode_String)) {
                log.info("checkAuthen|ParamCheck|" + paramCheck + "|Security|" + security + "|System Security|" + encode_String);
                return true;
            } else {
                log.info("checkAuthen|SHA don't Match|ParamCheck|" + paramCheck + "|Security|" + security + "|System Security|" + encode_String);
            }

        } catch (Exception e) {
            log.error("checkAuthen|Msisdn|" + username + "|Lang|" + language + "|Timestamp|" + timestamp + "|ClientType|" + clientType + "|Revision|" + revision + "|Exception|" + e.getMessage(), e);
        }
        return false;
    }

    @RequestMapping(value = "/signin", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject signin(@RequestParam(value = "username", required = true) String username,
                         @RequestParam(value = "password", required = true) String password,
                         @RequestParam(required = false, value = "language", defaultValue = "rn") String language,
                         @RequestParam(required = false, value = "timestamp", defaultValue = "") Long timestamp,
                         @RequestParam(required = false, value = "security", defaultValue = "") String security,
                         @RequestParam(required = false, value = "clientType") String clientType,
                         @RequestParam(required = false, value = "revision") String revision,
                         HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String LOG_NAME = "signin";
        long start = System.currentTimeMillis();

        try {
            log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|Lang|" + language + "|Timestamp|" + timestamp + "|Security|" + security + "|ClientType|" + clientType + "|Revision|" + revision);
            // check authen
            if (StringUtils.isNotEmpty(security)) {
                if (!checkAuthen(appConfig.getAPI_KEY, username, language, timestamp, clientType, revision, security)) {
                    jsonObject.addProperty("code", 407);
                    jsonObject.addProperty("message", "Check Authentication fail");
                    return jsonObject;
                }
            }
            // check format username
            if (!ReengUtils.isPhoneNumberNational(username)) {
                log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|Invalid phone number");
                jsonObject.addProperty("code", 401);
                jsonObject.addProperty("message", "Invalid phone number");
                return jsonObject;
            }
            // check username exist
            if (!loginService.isPhoneNumberExist(username)) {
                log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|Account not exist");
                jsonObject.addProperty("code", 402);
                jsonObject.addProperty("message", "Account not exist");
                return jsonObject;
            }
            // check password
            Users_Login usersLogin = loginService.getUser(username);
            if (usersLogin != null) {
                if (usersLogin.getPassword().equals(password)) {
//                    String format_phone_number = username.replace("+", "");
//                    String token = System.currentTimeMillis() + format_phone_number;
//                    Date date = new Date();
//                    date.setYear(date.getYear() + 1);
                    // random code
                    String code = ReengUtils.genCode(100000, 999999);
                    int is_sigin = loginService.is_Signin(usersLogin, code);
                    if (is_sigin > 0) {
                        log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|OTP|" + code + "|Sign-in successful");
                        jsonObject.addProperty("code", 200);
                        jsonObject.addProperty("message", "Sign-in successful");
                        jsonObject.addProperty("token", code);
//                        jsonObject.addProperty("token_expired", date.getTime());
                    } else {
                        log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|Sign-in unsuccessful");
                        jsonObject.addProperty("code", 405);
                        jsonObject.addProperty("message", "Sign-in unsuccessful");
                    }

                } else {
                    log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|Wrong password");
                    jsonObject.addProperty("code", 406);
                    jsonObject.addProperty("message", "Wrong password");
                    return jsonObject;
                }
            } else {
                log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|Account not exist");
                jsonObject.addProperty("code", 402);
                jsonObject.addProperty("message", "Account not exist");
                return jsonObject;
            }
            long proc = System.currentTimeMillis() - start;
            log.info(LOG_NAME + "|Username|" + username + "|Password|" + password + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(LOG_NAME + "|Username|" + username + "|Password|" + password + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Sign-in fail");
        }
        return jsonObject;
    }

    @RequestMapping(value = "/update/password", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject updatePassword(@RequestParam(value = "username", required = true) String username,
                                 @RequestParam(value = "old_password", required = true) String old_password,
                                 @RequestParam(value = "new_password", required = true) String new_password,
                                 @RequestParam(required = false, value = "language", defaultValue = "rn") String language,
                                 @RequestParam(required = false, value = "timestamp", defaultValue = "") Long timestamp,
                                 @RequestParam(required = false, value = "security", defaultValue = "") String security,
                                 @RequestParam(required = false, value = "clientType") String clientType,
                                 @RequestParam(required = false, value = "revision") String revision,
                                 HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String LOG_NAME = "updatePassword";
        long start = System.currentTimeMillis();
        try {
            log.info(LOG_NAME + "|Username|" + username + "|Old_password|" + old_password + "|New_password|" + new_password
                    + "|Lang|" + language + "|Timestamp|" + timestamp + "|Security|" + security + "|ClientType|"
                    + clientType + "|Revision|" + revision);
            // check authen
            if (StringUtils.isNotEmpty(security)) {
                if (!checkAuthen(appConfig.getAPI_KEY, username, language, timestamp, clientType, revision, security)) {
                    jsonObject.addProperty("code", 407);
                    jsonObject.addProperty("message", "Check Authentication fail");
                    return jsonObject;
                }
            }
            // check format username
            if (!ReengUtils.isPhoneNumberNational(username)) {
                log.info(LOG_NAME + "|Username|" + username + "|Invalid Phone Number");
                jsonObject.addProperty("code", 401);
                jsonObject.addProperty("message", "Invalid Phone Number");
                return jsonObject;
            }
            // check username exist
            if (!loginService.isPhoneNumberExist(username)) {
                log.info(LOG_NAME + "|Username|" + username + "|Account not exist");
                jsonObject.addProperty("code", 402);
                jsonObject.addProperty("message", "Account not exist");
                return jsonObject;
            }
            // check password
            Users_Login usersLogin = loginService.getUser(username);
            if (usersLogin != null) {
                if (usersLogin.getPassword().equals(old_password)) {
                    int is_sigin = loginService.updatePassword(usersLogin, new_password);
                    if (is_sigin > 0) {
                        jsonObject.addProperty("code", 200);
                        jsonObject.addProperty("message", "Update password successful");
                    } else {
                        jsonObject.addProperty("code", 405);
                        jsonObject.addProperty("message", "Update password unsuccessful");
                    }
                } else {
                    log.info(LOG_NAME + "|Username|" + username + "|Old_password|" + old_password + "|Real old_password|"
                            + usersLogin.getPassword() + "|Wrong password");
                    jsonObject.addProperty("code", 406);
                    jsonObject.addProperty("message", "Wrong password");
                    return jsonObject;
                }
            } else {
                log.info(LOG_NAME + "|Username|" + username + "|Account not exist");
                jsonObject.addProperty("code", 402);
                jsonObject.addProperty("message", "Account not exist");
                return jsonObject;
            }
            long proc = System.currentTimeMillis() - start;
            log.info(LOG_NAME + "|Username|" + username + "|Old_password|" + old_password + "|New_password|" + new_password + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(LOG_NAME + "|Username|" + username + "|Old_password|" + old_password + "|New_password|" + new_password + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Update password fail");
        }
        return jsonObject;
    }

    @RequestMapping(value = "/forgot/password", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject checkForgotPassword(@RequestParam(value = "username", required = true) String username,
                                      @RequestParam(value = "otp", required = true) String otp,
                                      @RequestParam(required = false, value = "language", defaultValue = "rn") String language,
                                      @RequestParam(required = false, value = "timestamp", defaultValue = "") Long timestamp,
                                      @RequestParam(required = false, value = "security", defaultValue = "") String security,
                                      @RequestParam(required = false, value = "clientType") String clientType,
                                      @RequestParam(required = false, value = "revision") String revision,
                                      HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String LOG_NAME = "checkForgotPassword";

        try {
            log.info(LOG_NAME + "|Username|" + username + "|OTP|" + otp
                    + "|Lang|" + language + "|Timestamp|" + timestamp + "|Security|" + security + "|ClientType|"
                    + clientType + "|Revision|" + revision);
            // check authen
            if (StringUtils.isNotEmpty(security)) {
                if (!checkAuthen(appConfig.getAPI_KEY, username, language, timestamp, clientType, revision, security)) {
                    jsonObject.addProperty("code", 407);
                    jsonObject.addProperty("message", "Check Authentication fail");
                    return jsonObject;
                }
            }
            // check format username
            if (!ReengUtils.isPhoneNumberNational(username)) {
                log.info(LOG_NAME + "|Username|" + username + "|Invalid Phone Number");
                jsonObject.addProperty("code", 401);
                jsonObject.addProperty("message", "Invalid Phone Number");
                return jsonObject;
            }
            Users_Login usersLogin = loginService.getUserOTP(username);
            if (usersLogin != null) {
                if (otp.equals(usersLogin.getPassword())) {
                    Users_Login usersLogin1 = loginService.getUser(username);
                    if (usersLogin1 != null) {
                        jsonObject.addProperty("code", 200);
                        jsonObject.addProperty("message", "Check otp success");
                        jsonObject.addProperty("data", usersLogin1.getPassword());
                    } else {
                        log.info(LOG_NAME + "|Username|" + username + "|Account not registered");
                        jsonObject.addProperty("code", 402);
                        jsonObject.addProperty("message", "Account not registered");
                    }
                } else {
                    log.info(LOG_NAME + "|Username|" + username + "|OTP|" + otp + "|Real OTP|" + usersLogin.getPassword());
                    jsonObject.addProperty("code", 404);
                    jsonObject.addProperty("message", "OTP wrong");
                }

            } else {
                log.info(LOG_NAME + "|Username|" + username + "|Account not exist");
                jsonObject.addProperty("code", 403);
                jsonObject.addProperty("message", "Account not exist");
            }

            long proc = System.currentTimeMillis() - start;
            log.info(LOG_NAME + "|Msisdn|" + username + "|OTP|" + otp + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(LOG_NAME + "|Msisdn|" + username + "|OTP|" + otp + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Check otp fail");
        }
        return jsonObject;
    }

    @RequestMapping(value = "/biometry/signin", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject biometrySignin(@RequestParam(value = "username", required = true) String username,
                                 @RequestParam(value = "device_id", required = true) String device_id,
                                 @RequestParam(required = false, value = "language", defaultValue = "rn") String language,
                                 @RequestParam(required = false, value = "timestamp", defaultValue = "") Long timestamp,
                                 @RequestParam(required = false, value = "security", defaultValue = "") String security,
                                 @RequestParam(required = false, value = "clientType") String clientType,
                                 @RequestParam(required = false, value = "revision") String revision,
                                 HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String LOG_NAME = "biometrySignin";
        long start = System.currentTimeMillis();
        try {
            log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Lang|" + language +
                    "|Timestamp|" + timestamp + "|Security|" + security + "|ClientType|" + clientType + "|Revision|" + revision);
            // check authen
            if (StringUtils.isNotEmpty(security)) {
                if (!checkAuthen(appConfig.getAPI_KEY, username, language, timestamp, clientType, revision, security)) {
                    jsonObject.addProperty("code", 407);
                    jsonObject.addProperty("message", "Check Authentication fail");
                    return jsonObject;
                }
            }
            // check format username
            if (!ReengUtils.isPhoneNumberNational(username)) {
                log.info(LOG_NAME + "|Username|" + username + "|Invalid Phone Number");
                jsonObject.addProperty("code", 401);
                jsonObject.addProperty("message", "Invalid Phone Number");
                return jsonObject;
            }
            Users_Login usersLogin = loginService.getBiometryUser(username, device_id);
            log.info("DATA|" + new Gson().toJson(usersLogin));
            if (usersLogin != null) {
                if (usersLogin.getIs_register() == 1) {
                    String code = "";
                    if (appConfig.getLstMsisdn4Test().indexOf(username) != -1) {
                        code = "190590";
                    } else {
                        code = ReengUtils.genCode(100000, 999999);
                    }
                    int is_sigin = loginService.is_Signin(usersLogin, code);
                    if (is_sigin > 0) {
                        log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|OTP|" + code + "|Sign-in successful");
                        jsonObject.addProperty("code", 200);
                        jsonObject.addProperty("message", "Sign-in successful");
                        jsonObject.addProperty("token", code);
                    } else {
                        log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Sign-in unsuccessful");
                        jsonObject.addProperty("code", 402);
                        jsonObject.addProperty("message", "Sign-in unsuccessful");
                    }
                } else {
                    if (appConfig.getLstMsisdn4Test().indexOf(username) != -1 || getRemainOTP(username) <= Integer.parseInt(appConfig.get_OTP_REMAIN())) {
                        String smsBody = generateOTPBody(usersLogin.getOtp());
                        log.info("SMS_BODY: " + smsBody);
                        String msg = makeSms(username, smsBody);
                        MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
                        rabbitTemplate.send(appConfig.getOTPQueue(), new Message(msg.getBytes(), prop));
                    }
                    log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Device_id not exist");
                    jsonObject.addProperty("code", 201);
                    jsonObject.addProperty("message", "Device_id not exist");
                    jsonObject.addProperty("token", usersLogin.getOtp());
                }
            } else {
                log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Device_id not exist");
                jsonObject.addProperty("code", 403);
                jsonObject.addProperty("message", "Device_id not exist");
            }
            long proc = System.currentTimeMillis() - start;
            log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Sign-in fail");
        }
        return jsonObject;
    }

    @RequestMapping(value = "/biometry/register", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject biometryRegister(@RequestParam(value = "username", required = true) String username,
                                   @RequestParam(value = "device_id", required = true) String device_id,
                                   @RequestParam(value = "otp", required = true) String otp,
                                   @RequestParam(required = false, value = "language", defaultValue = "rn") String language,
                                   @RequestParam(required = false, value = "timestamp", defaultValue = "") Long timestamp,
                                   @RequestParam(required = false, value = "security", defaultValue = "") String security,
                                   @RequestParam(required = false, value = "clientType") String clientType,
                                   @RequestParam(required = false, value = "revision") String revision,
                                   HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String LOG_NAME = "biometryRegister";
        long start = System.currentTimeMillis();
        try {
            log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Otp|" + otp + "|Lang|" + language +
                    "|Timestamp|" + timestamp + "|Security|" + security + "|ClientType|" + clientType + "|Revision|" + revision);
            // check authen
            if (StringUtils.isNotEmpty(security)) {
                if (!checkAuthen(appConfig.getAPI_KEY, username, language, timestamp, clientType, revision, security)) {
                    jsonObject.addProperty("code", 407);
                    jsonObject.addProperty("message", "Check Authentication fail");
                    return jsonObject;
                }
            }
            // check format username
            if (!ReengUtils.isPhoneNumberNational(username)) {
                log.info(LOG_NAME + "|Username|" + username + "|Invalid Phone Number");
                jsonObject.addProperty("code", 401);
                jsonObject.addProperty("message", "Invalid Phone Number");
                return jsonObject;
            }
            Users_Login usersLogin = loginService.getBiometryRegister(username, device_id);

            log.info("DATA|" + new Gson().toJson(usersLogin));
            if (usersLogin != null) {
                if (usersLogin.getIs_register() == 1) {
                    jsonObject.addProperty("code", 203);
                    jsonObject.addProperty("message", "Account existed");
                    return jsonObject;
                }
                if (otp.equals(usersLogin.getOtp())) {
                    String code = "";
                    if (appConfig.getLstMsisdn4Test().indexOf(username) != -1) {
                        code = "190590";
                    } else {
                        code = ReengUtils.genCode(100000, 999999);
                    }

                    int is_biometry = loginService.saveBiometryUser(usersLogin);
                    int is_sigin = loginService.is_Signin(usersLogin, code);
                    if (is_sigin > 0 && is_biometry > 0) {
                        log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Sign-in successful");
                        jsonObject.addProperty("code", 200);
                        jsonObject.addProperty("message", "Sign-in successful");
                        jsonObject.addProperty("token", code);
                    } else {
                        log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Sign-in unsuccessful");
                        jsonObject.addProperty("code", 402);
                        jsonObject.addProperty("message", "Sign-in unsuccessful");
                    }
                } else {
                    log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Otp|" + otp + "|Real Otp|" + usersLogin.getOtp());
                    jsonObject.addProperty("code", 406);
                    jsonObject.addProperty("message", "Wrong otp");
                }
            } else {
                log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Device_id not exist");
                jsonObject.addProperty("code", 403);
                jsonObject.addProperty("message", "Device_id not exist");
            }

            long proc = System.currentTimeMillis() - start;
            log.info(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Otp|" + otp + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(LOG_NAME + "|Username|" + username + "|Device_id|" + device_id + "|Otp|" + otp + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Sign-in fail");
        }
        return jsonObject;
    }

    private String generateOTPBody(String otp) {
        return (appConfig.getTmOtpSMSContent() + " " + otp);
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

    private long getRemainOTP(String ip) {
        String key = "OTP_Remain:" + ip;
        try {
            long result = redisService.getRedisUICluster().opsForValue().increment(key, 1);
            log.info("getRemainOTP|Key|" + key + "|Result|" + result);
            if (result == 1) {
                redisService.getRedisUICluster().expire(key, Integer.parseInt(appConfig.get_OTP_TIMEOUT()), TimeUnit.MINUTES);
            }
            return result;
        } catch (Exception e) {
            log.error("getRemainOTP|IP|" + ip + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    @RequestMapping(value = "/send/sms", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject sendSMSOA(@RequestParam(value = "msisdn") String msisdn,
                            @RequestParam(value = "pkgName") String pkgName) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            log.info("sendSMSOA|Msisdn|" + msisdn + "|Package|" + pkgName + "|START");
            myTelemorService.sendSMS(msisdn, pkgName);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("pkgName", pkgName);
            jsonObject.addProperty("data", msisdn);
            long proc = System.currentTimeMillis() - start;
            log.info("sendSMSOA|Msisdn|" + msisdn + "|Package|" + pkgName + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("sendSMSOA|Msisdn|" + msisdn + "|Body|" + pkgName + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("pkgName", pkgName);
            jsonObject.addProperty("data", msisdn);
        }
        return jsonObject;
    }

    public static void main(String[] args) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        String paramCheck = "0349006629en123ringme";
        byte[] encodedhash = digest.digest(
                paramCheck.getBytes(StandardCharsets.UTF_8));
        String sec = bytesToHex(encodedhash);
        System.out.println(sec);
    }

    private static String bytesToHex(byte[] hash) {
        StringBuilder hexString = new StringBuilder(2 * hash.length);
        for (int i = 0; i < hash.length; i++) {
            String hex = Integer.toHexString(0xff & hash[i]);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
