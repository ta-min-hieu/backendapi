/**
 * O * ann3cplus
 */
package com.ringme.superapp.api.controller.v21;

import com.google.gson.*;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mongo.entity.UsersAvatar;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.dao.mysql.UsersLumicareDao;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.UsersLumicare;
import com.ringme.superapp.api.dto.*;
import com.ringme.superapp.api.dto.response.Response;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.service.*;
import com.ringme.superapp.api.service.lumicare.LumicareService;
import com.ringme.superapp.api.task.EventConfigTask;
import com.ringme.superapp.api.task.MysqlUserInfoTask;
import com.ringme.superapp.api.task.SyncTaskHelper;
import com.ringme.superapp.api.utils.*;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang.math.NumberUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.convert.ConverterNotFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.WebApplicationContext;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 */
@RequestMapping("/user")
@Controller
class MySqlUserInfoControllerV21 {

    private static final Logger logger = LogManager.getLogger(MySqlUserInfoControllerV21.class);

    @Autowired
    private AuthenticationService authService;

    @Autowired
    private UsersDao userDao;

    @Autowired
    UsersLumicareDao usersLumicareDao;

    @Autowired
    private UserInfoService userInfoService;

    @Autowired
    private UserInfoCollection userInfoCollection;
    @Autowired
    private RedisService redisService;

    @Autowired
    private AppConfig appConfig;
    private static final ThreadLocal<SimpleDateFormat> formatter = new ThreadLocal<SimpleDateFormat>() {
        @Override
        protected SimpleDateFormat initialValue() {
            return new SimpleDateFormat("yyyy-MM-dd");
        }
    };

    @Autowired
    private RSAService rsaService;


    @Autowired
    private ChangeManagerService changeManagerService;

    @Autowired
    private UserInfoCollection userInfoMongoDao;

    @Autowired
    LumicareService lumicareService;

    @Autowired
    private WebApplicationContext context;
    private final String KEY_USER_RES = "up:%s";


    private static Logger logkpi = LogManager.getLogger("header-log");

//    /**
//     * remove anh trong album
//     *
//     * @param dataEncrypt
//     * @param reqTime
//     * @param imageId
//     * @param
//     * @return
//     */
//    @RequestMapping(value = "/removeImage", method = {RequestMethod.GET,
//            RequestMethod.POST}, produces = "application/json;charset=utf-8")
//    @ResponseBody
//    public JsonObject removeImage(
//                                  @RequestParam(value = "imageId") String imageId, //
//                                  @RequestParam("reqTime") String reqTime, //
//                                  @RequestParam("dataEncrypt") String dataEncrypt, //
//                                  HttpServletRequest request) {
//        String msisdn = authService.getUserNameFromHttpRequest(request);
//        String debugInfo = "[REMOVE_IMAGE]|msisdn=" + msisdn + "|reqTime=" + reqTime + "|imageId=" + imageId
//                + "|dataEncrypt=" + dataEncrypt;
//
//        JsonObject result = new JsonObject();
//        try {
//            long start = System.currentTimeMillis();
//            String key = msisdn + "%1$s" + imageId + reqTime;
//
//            JsonSms jsonSms = rsaService.validate(dataEncrypt, msisdn, key);
//            // auth
//            authService.authen(msisdn, jsonSms.getToken());
//
//            if (imageId == null) {
//                logger.info(debugInfo);
//                logger.info("[REMOVE_IMAGE]|msisdn=" + msisdn + "|BAD_REQUEST_ERROR");
//                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
//            }
//
//            String sid = imageId;
//            userInfoMongoDao.deleteProfileImage(sid);
//            //
//            JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
//            result = rsJson;
//            // remove cache
//            String u_ = ReengUtils.convertNumberold2new(msisdn);
//            String rkey = String.format("up:%s", u_);
//            redisService.getRedisUICluster().expire(rkey, 60, TimeUnit.SECONDS);
//
////            deleteImageOnmedia(msisdn, imageId);
//
//            logger.info("[REMOVE_IMAGE]|msisdn=" + msisdn + "|imageId=" + imageId
//                    + "|ExecuteTime: " + (System.currentTimeMillis() - start));
//        } catch (ReengNotAuthorizedException re) {
//            logger.error(debugInfo, re);
//            logger.error("[REMOVE_IMAGE]|msisdn=" + msisdn + "|ReengNotAuthorizedException");
//            result = re.getReengCode().getOtpJsonObj();
//        } catch (Exception e) {
//            logger.error(debugInfo, e);
//            logger.error("[REMOVE_IMAGE]|msisdn=" + msisdn + "|" + e.getMessage(), e);
//            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//        }
//        return result;
//    }

    @RequestMapping(value = "/setState/v1", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject setState(
                               @RequestParam("status") String status, //
                               @RequestParam(value = "clientType", required = false, defaultValue = "") String clientType, //
                               @RequestParam(value = "revision", required = false, defaultValue = "") String revision, //
                               @RequestParam(value = "desktop", required = false, defaultValue = "") String desktop, //
                               @RequestParam("reqTime") Long reqTime, //
                               @RequestParam("dataEncrypt") String dataEncrypt, //
                               HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String debugInfo = "[SET_STATUS_V2.1]|msisdn=" + msisdn + "|reqTime" + reqTime + "|status=" + status
                + "|desktop=" + desktop;

        // logger.info("[SET_STATUS_V2.1]|msisdn=" + msisdn + "|reqTime" +
        // reqTime);

        try {
            long start = System.currentTimeMillis();

            // String keyMD5 = msisdn + "%1$s" + reqTime;
            // JsonSms jsonSms = rsaService.validate(dataEncrypt, msisdn,
            // keyMD5);
            // authService.authen(msisdn, jsonSms.getToken());
            if (StringUtils.isNotEmpty(dataEncrypt)) {
                authService.checkAuthorizationV2("SET_STATUS_V2.1", request, reqTime, dataEncrypt, msisdn);
            }
            //status = contentFilter.filterStatus(" " + status + " ").trim();

//            if (userDao.updateUserStatus(msisdn, EmojiParser.parseToAliases(status))) {
//                String stamp = String.valueOf(System.currentTimeMillis());
//                changeManagerService.addChangeInfo(msisdn, ChangeManagerService.status, status, stamp);
//                Map<String, Object> map = new HashMap<String, Object>();
//                map.put("msisdn", msisdn);
//                map.put("stamp", stamp);
//                map.put("type", "profile_status");
//                map.put("status", EmojiParser.parseToAliases(status));
//                map.put("action", "POST");
//                String msg = ReengUtils.toJson(map);
//                logger.info("[SET_STATUS_V2.1]|SEND QUEUE " + config.getUploadAlbumQueue() + " msisdn=" + msisdn
//                        + "|msg=" + msg);
//                rabbitmq.sendMessage2Queue139(config.getUploadAlbumQueue(), msg);
//            } else {
//                logger.error(debugInfo);
//                logger.info("[SET_STATUS_V2.1]|msisdn=" + msisdn + "|ERROR_INTERNAL");
//                return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//            }

            JsonObject jsonReturn = ReengCode.SUCCESSFUL.getOtpJsonObj();
            jsonReturn.addProperty("status", status);
            logger.info("[SET_STATUS_V2.1]|msisdn=" + msisdn + "|ExecuteTime: "
                    + (System.currentTimeMillis() - start));
            // logger.info(logInfo + " - result = " + result);

            sendEventConfig(msisdn, clientType, desktop, "GET_USER_INFO");

            return jsonReturn;
        } catch (ConverterNotFoundException e) {
            logger.error(debugInfo);
            logger.error("[SET_STATUS_V2.1]|msisdn=" + msisdn + "|ConverterNotFoundException", e);
            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        } catch (Exception e) {
            logger.error(debugInfo);
            logger.error("[SET_STATUS_V2.1]|msisdn=" + msisdn + "|" + e.getMessage(), e);
            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }

    }
    @RequestMapping(value = "/setPermission", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject setPermistion(
                                    @RequestParam("dataEncrypt") String dataEncrypt, //
                                    @RequestParam("reqTime") String reqTime, //
                                    @RequestParam("permission") String permission, //
                                    HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String debugInfo = "[SET_PERMISSION]|msisdn=" + msisdn + "|reqTime=" + reqTime + "|permission=" + permission
                + "|dataEncrypt=" + dataEncrypt;

        logger.info("[SET_PERMISSION]|msisdn=" + msisdn + "|reqTime=" + reqTime);

        JsonObject result = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            String keyMD5 = msisdn + "%1$s" + permission + reqTime;
            JsonSms jsonSms = rsaService.validate(dataEncrypt, msisdn, keyMD5);
            authService.authen(msisdn, jsonSms.getToken());
            //
            if (userDao.updateUserPermission(msisdn, permission)) {
                result = ReengCode.SUCCESSFUL.getOtpJsonObj();
                String stamp = String.valueOf(System.currentTimeMillis());
                changeManagerService.addChangeInfo(msisdn, ChangeManagerService.permission, permission, stamp);

            } else {
                result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }
            logger.info("[SET_PERMISSION]|msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
        } catch (ReengNotAuthorizedException re) {
            logger.error(debugInfo);
            logger.info("[SET_PERMISSION]|msisdn=" + msisdn + "|ReengNotAuthorizedException", re);

            return re.getReengCode().getOtpJsonObj();
        } catch (ConverterNotFoundException e) {
            logger.error(debugInfo);
            logger.error("[SET_PERMISSION]|msisdn=" + msisdn + "|ConverterNotFoundException", e);
            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        } catch (Exception e) {
            logger.error(debugInfo);
            logger.error("[SET_PERMISSION]|msisdn=" + msisdn + "|" + e.getMessage(), e);
            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
        logger.debug(debugInfo + "|result=" + result);
        return result;
    }

    // co nhan nhac nho ve sinh nhat cua ban be hay khong
    @RequestMapping(value = "/setBirthdayReminder", method = RequestMethod.POST, produces = "application/json")
    @ResponseBody
    public JsonObject setBirthdayReminder(
                                          @RequestParam(value = "birthdayReminder", required = true) int birthdayReminder, //
                                          @RequestParam("timestamp") long timestamp, //
                                          @RequestParam(required = false, value = "security") String security,
                                          HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        try {

            logger.info("[SetBirthdayReminder]  misdn=" + msisdn + " birthdayReminderEnable=" + birthdayReminder
                    + " timestamp=" + timestamp + " security=" + security);

            long start = System.currentTimeMillis();
            try {
                String token = redisService.getUserToken(msisdn);
                String md5String = ReengUtils.encryptMD5(msisdn + birthdayReminder + token + timestamp);
                if (!rsaService.validate2(msisdn, token, md5String, security)) {
                    logger.warn("[BirthdayConfigController]|FAIL|msisdn=" + msisdn + "|birthdayReminderEnable="
                            + birthdayReminder + "|Authentication was fail");
                    return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();
                }
            } catch (Exception e) {
                logger.error(e);
                return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();
            }

            userInfoMongoDao.updateBirthdayReminder(msisdn, birthdayReminder);

            JsonObject result = ReengCode.SUCCESSFUL.getOtpJsonObj();

            logger.info("[BirthdayConfigController] SUCCESSFUL |  msisdn=" + msisdn + "|ExecuteTime: "
                    + (System.currentTimeMillis() - start));

            return result;
        } catch (Exception e) {
            logger.error("[BirthdayConfigController]  FAIL msisdn=" + msisdn);
            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }

    }



    @RequestMapping(value = "/setUserInfo/v3", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject setUserInfoV3(
                                    @RequestParam("info") String info, //
                                    @RequestParam(value = "clientType", required = false, defaultValue = "") String clientType, //
                                    @RequestParam(value = "revision", required = false, defaultValue = "") String revision, //
                                    @RequestParam(value = "desktop", required = false, defaultValue = "") String desktop, //
                                    @RequestParam("timestamp") Long timeStamp, //
                                    @RequestParam(required = false, value = "security") String dataEncrypt, //
                                    HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        // String logInfo = "[SETUSERINFOV3] - msisdn: " + msisdn;
        String debugInfo = "[SET-USER-INFO-V3]|msisdn=" + msisdn + "|info=" + info + "|timeStamp=" + timeStamp
                + "|desktop=" + desktop + "|clientType=" + clientType + "|revision=" + revision;
        logger.info("SET-USER-INFO-V3|Msisdn|" + msisdn + "|" + info + "|Security|" + dataEncrypt);
        logger.info(debugInfo);
        JsonObject result = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            String tokenClient = "";
            if (StringUtils.isNotEmpty(dataEncrypt)) {
                AuthenResult ars = authService.checkAuthorizationV2("GET_PROFILE", request, timeStamp, dataEncrypt, msisdn, info,
                        clientType, revision, desktop);

                tokenClient = ars.getClientToken();
            }

            // check input
            JsonParser jsonParser = new JsonParser();
            JsonObject jsonObject = (JsonObject) jsonParser.parse(info);
            String name = null;
            int gender = -1;

            String birthdayStr = "";
            String facebookId = null;
            String u_ = ReengUtils.convertNumberold2new(msisdn);
            String key = String.format(KEY_USER_RES, u_);
            try {
                name = jsonObject.get("name").getAsString();
                //name = contentFilter.filterName(" " + name + " ").trim();
                gender = jsonObject.get("gender").getAsInt();
                birthdayStr = jsonObject.get("birthdayStr").getAsString();

                JsonArray emails = jsonObject.getAsJsonArray("emails");
                if (emails != null) {
                    String mail_list = "";
                    for (JsonElement el : emails) {
                        mail_list += el.getAsString();
                    }
                    MysqlUserInfoTask infoTask = new MysqlUserInfoTask(context, msisdn, 1, mail_list, "", 0, null, "");
                    SyncTaskHelper.getInstance().executeTask(infoTask);
                    // userDao.insertOrUpdateUserEmails(msisdn, mail_list);
                }
            } catch (NullPointerException en) {
                logger.error(debugInfo);
                logger.error("[SET-USER-INFO-V3]|NullPointerException|" + jsonObject, en);
                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
            }

            String pattern = "MM-dd-yyyy";
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
            Date dateBirthday = null;
            try {
                dateBirthday = formatter.get().parse(birthdayStr);
            } catch (Exception e) {
                dateBirthday = simpleDateFormat.parse("01-01-1900");
                logger.info("[SET-USER-INFO-V3]|invalid birthday: " + e.getMessage(), e);
            }
            String status = "";
            if (jsonObject.get("status") != null) {
                status = jsonObject.get("status").getAsString();
            }

            // set

            //String stamp = String.valueOf(System.currentTimeMillis());
            //changeManagerService.addChangeInfo(msisdn, ChangeManagerService.name, name, stamp);
            //changeManagerService.addChangeInfo(msisdn, ChangeManagerService.birthday, birthdayStr, stamp);
            //changeManagerService.addChangeInfo(msisdn, ChangeManagerService.gender, String.valueOf(gender), stamp);

            userInfoService.updateNameBirthdayGender(msisdn, name, dateBirthday, gender, status);

            MysqlUserInfoTask infoTask = new MysqlUserInfoTask(context, msisdn, 2, "", name, gender, dateBirthday, facebookId);
            SyncTaskHelper.getInstance().executeTask(infoTask);

            JsonObject jsonReturn = ReengCode.SUCCESSFUL.getOtpJsonObj();
            jsonReturn.addProperty("gender", gender);
            jsonReturn.addProperty("name", name);
            jsonReturn.addProperty("birthdayStr", birthdayStr);
            jsonReturn.addProperty("gender", gender);

            JsonObject data = jsonReturn;

            String dataEnc = XXTea.encryptToBase64String(data.toString(), tokenClient);
            JsonObject obj = new JsonObject();
            obj.addProperty("code", "200");
            obj.addProperty("data", dataEnc);

            result = obj;

            /* SEND NOTIFY TO OTHER PLATFORM UPDATE USER INFO */
            logger.info("[SET-USER-INFO-V3] send event config to update info: " + msisdn + ", desktop: " + desktop + ", clientType: " + clientType);
            sendEventConfig(msisdn, clientType, desktop, "GET_USER_INFO");

        } catch (ConverterNotFoundException e) {
            logger.error(debugInfo);
            logger.error("[SET-USER-INFO-V3]|msisdn=" + msisdn + "|ConverterNotFoundException", e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        } catch (Exception e) {
            logger.error(debugInfo);
            logger.error("[SET-USER-INFO-V3]|msisdn=" + msisdn + "|" + e.getMessage(), e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
        logger.info("[SET-USER-INFO-V3] msisdn: " + msisdn + "|ExecuteTime: "
                + (System.currentTimeMillis() - start));
        return result;
    }


    @RequestMapping(value = "/getUserInfo/v3", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject getUserInfoV3(
                                    @RequestParam("timestamp") String timeStamp, //
                                    @RequestParam(required = false, value = "security") String dataEncrypt, //
                                    @RequestHeader(value = "appName", required = false) String appName,
                                    HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String debugInfo = "getUserInfoV3| msisdn=" + msisdn + "|timeStamp=" + timeStamp;
        logger.info("getUserInfoV3|msisdn|" + msisdn + "|timeStamp|" + timeStamp + "|Secutiry|" + dataEncrypt);
        try {
            long start = System.currentTimeMillis();
            String key = "";
            if (StringUtils.isNotEmpty(dataEncrypt)) {
                AuthenResult authenResult = authService.checkAuthorizationV2("GET_PROFILE", request, Long.parseLong(timeStamp),
                        dataEncrypt, msisdn);
                key = authenResult.getClientToken();
            }

            JsonObject rs;
            if(appName != null && !appName.isEmpty() && appName.equals("lumicare")) {
                UsersLumicare userInfo = lumicareService.getUserInfoLumicare(msisdn);

                rs = genGetUserV2(msisdn, userInfo);
            } else {
                UserInfo userInfo = userInfoService.getProfileRes(msisdn);
                rs = genGetUserV2(msisdn, userInfo);
            }
            logger.info("getUserInfoV3|msisdn|" + msisdn + "|DATA|" + rs + "|ExecuteTime|" + (System.currentTimeMillis() - start));

//            String dataEnc = XXTea.encryptToBase64String(rs, authenResult.getClientToken());
            String dataEnc = XXTea.encryptToBase64String(rs.toString(), key);
            JsonObject obj = new JsonObject();
            obj.addProperty("code", "200");
            obj.addProperty("data", dataEnc);
            logger.info("getUserInfoV3|Msisdn|" + msisdn + "|DATA|" + obj);
            return obj;
        } catch (com.ringme.superapp.api.exception.ReengNotAuthorizedException ex) {
            logger.error(debugInfo, ex);
            return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();
        } catch (Exception e) {
            logger.error("getUserInfoV3|msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
    }





    @RequestMapping(value = "/getListAvatar", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject getListAvatar(
                                    @RequestParam(value = "contact") String contact, //
                                    @RequestParam("clientType") String clientType, //
                                    @RequestParam("revision") String revision, //
                                    @RequestParam("timestamp") long timeStamp, //
                                    @RequestParam(required = false, value = "security") String dataEncrypt, //
                                    HttpServletRequest httpServletRequest) {
        String msisdn = authService.getUserNameFromHttpRequest(httpServletRequest);
        long start = System.currentTimeMillis();
        String logPrefix = "[LIST_AVATAR]|msisdn=" + msisdn;
        String debugInfo = logPrefix + "|contact=" + contact + "|reqTime=" + timeStamp + "|contact=" + contact
                + "|dataEncrypt=" + dataEncrypt;
        JsonObject result = new JsonObject();
        try {
            // valid
            if (StringUtils.isEmpty(contact)) {
                logger.error(debugInfo + "|BAD_REQUEST_ERROR");
                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
            }
            // Authen
            String cToken = "";
            if (StringUtils.isNotEmpty(dataEncrypt)) {
                AuthenResult aRet = authService.checkAuthorizationV2(logPrefix, httpServletRequest, timeStamp, dataEncrypt, msisdn, contact,
                        clientType, revision);
                cToken = aRet.getClientToken();
            }
            // process
            JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();

            List<UsersAvatar> list = userInfoCollection.getListUsersAvatar(contact);

            if (CollectionUtils.isNotEmpty(list)) {
                for (UsersAvatar avatar : list) {
                    String tmp = avatar.getPath();
                    if (avatar.getPath().startsWith("edia1/")) {
                        tmp = "m" + avatar.getPath();
                    }
                    avatar.setImageUrl("/" + avatar.getMediasrv().replace("hlmocha86", "timor158") + "/" + tmp);
                    // clear
                    avatar.setPath(null);
                    avatar.setMediasrv(null);
                    avatar.setOnmediaId(avatar.getUname() + "_" + avatar.getLavatar());
                }
            }

            Gson gson = new GsonBuilder().create();
            JsonArray lAvatar = gson.toJsonTree(list).getAsJsonArray();

            rsJson.add("listUsersAvatar", lAvatar);

            result = rsJson;
            logger.info("[LIST_AVATAR] msisdn=" + msisdn + "|contact=" + contact + "|result|"
                    + result + "|ExecuteTime:" + (System.currentTimeMillis() - start));

        } catch (com.ringme.superapp.api.exception.ReengNotAuthorizedException re) {
            logger.error("[LIST_AVATAR]|msisdn=" + msisdn, re);
            result = re.getReengCode().getOtpJsonObj();
        } catch (Exception e) {
            logger.error(debugInfo);
            logger.error("[LIST_AVATAR]|msisdn=" + msisdn + "|" + e.getMessage(), e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }

        return result;
    }

    private void setCacheVipSatus(String msisdn, String type) {
        // redisService.getRedisUICluster().opsForHash().put(USERS_KEY + msisdn,
        // AUTO_CONVERT_SMS, type);

        redisService.getRedisUICluster().opsForValue().set("auto_convert_sms:" + msisdn, type, 1, TimeUnit.HOURS);
    }

    private void settingSMS(String msisdn, int type) {
        if (userDao.checkUserSettings(msisdn)) {
            userDao.updateMsisdnUserSettings(msisdn, type);
        } else {
            userDao.insertMsisdnUserSettings(msisdn, type);
        }
        setCacheVipSatus(msisdn, Integer.toString(type));
    }



    // //////////////////////////////////
    private JsonObject genGetUserV2(String username, UserInfo userInfo) {
        User mochaUser = userInfoMongoDao.getUserinfo(username);

        JsonObject jsonObj = ReengCode.SUCCESSFUL.getOtpJsonObj();

        if (StringUtils.isNotEmpty(mochaUser.getName())) {
            jsonObj.addProperty("name", mochaUser.getName());
        }

        jsonObj.addProperty("currOperator", mochaUser.getCurrOperator());

        if (mochaUser.getBirthday() != null) {
            jsonObj.addProperty("birthdayStr", ReengUtils.yyyyMMdd.get().format(mochaUser.getBirthday()));
        }

        jsonObj.addProperty("gender", mochaUser.getGender());

        jsonObj.addProperty("status", mochaUser.getStatus());

        if (mochaUser.getPermission() != null) {
            jsonObj.addProperty("permission", mochaUser.getPermission());
        }

        // nhungnt add birthday reminder 20/7/2017
//        if (mochaUser.getLavatar() != null) {
//            jsonObj.addProperty("lavatar", NumberUtils.toLong(mochaUser.getLavatar()));
//            UsersAvatar avatar = userInfoCollection.getLastAvatarByUname(username);
//            if (avatar != null) {
//                String avatar_url = appConfig.get_DOMAIN_MEDIA_SUPERAPP() + avatar.getPath();
//                jsonObj.addProperty("avatar", avatar_url);
//            }
//        }
        UsersAvatar avatar = userInfoCollection.getLastAvatarByUname(username);
        if (avatar != null) {
            String avatar_url = appConfig.getCdnDomainUrl() + avatar.getPath() + "?timestamp=" + avatar.getLavatar();
            jsonObj.addProperty("avatar", avatar_url);
        }
        if (mochaUser != null && mochaUser.getBirthday_reminder() != null) {
            jsonObj.addProperty("birthday_reminder", mochaUser.getBirthday_reminder());
        } else {
            // default = 1 nhu hien tai: co nhan nhac tin ban be
            jsonObj.addProperty("birthday_reminder", 1);
        }

        if (mochaUser != null) {
            jsonObj.addProperty("notification_view",
                    mochaUser.getNotification_view() == null ? 0 : mochaUser.getNotification_view());
            jsonObj.addProperty("newuser_notification",
                    mochaUser.getNewuser_notification() == null ? 0 : mochaUser.getNewuser_notification());

            if (StringUtils.isNotEmpty(mochaUser.getVirtualNumber())) {
                jsonObj.addProperty("virtualNumber", mochaUser.getVirtualNumber());
            }
            if (StringUtils.isNotEmpty(mochaUser.getIc_1())) {
                jsonObj.addProperty("ic_1", mochaUser.getIc_1());
            }
            if (StringUtils.isNotEmpty(mochaUser.getIc_2())) {
                jsonObj.addProperty("ic_2", mochaUser.getIc_2());
            }
        }

        if (userInfo != null) {
            if (userInfo.getHideStrangleHistory() != null) {
                jsonObj.addProperty("hideStrangleHistory", userInfo.getHideStrangleHistory());
            }
            String cover = userInfo.getCover();
            if (!StringUtils.isEmpty(cover)) {
                jsonObj.addProperty("cover", cover);
            }
            jsonObj.addProperty("coverSId", userInfo.getCoverSId());

            List<Album> albums = userInfo.getAlbums();

            if (albums != null && !CollectionUtils.isEmpty(albums)) {
                JsonArray albumArray = new JsonArray();
                for (Album album : albums) {
                    JsonObject jsonalbum = new JsonObject();
                    jsonalbum.addProperty("imageId", album.getImageId());
                    jsonalbum.addProperty("imageSId", album.getImageSId());
                    jsonalbum.addProperty("imageUrl", album.getImageUrl());
                    jsonalbum.addProperty("thumbUrl", album.getThumbUrl());
                    albumArray.add(jsonalbum);
                }
                jsonObj.add("albums", albumArray);
            }
        }
        // HungNQ - Tra them truong auto_receive_sms (setting ON/OFF SMS OUT)
        //int autoReceiveSms = receiveService.checkAutoReceiveSMS(mochaUser.getUsername());
        //int autoConvertSms = receiveService.checkAutoConvertSMS(mochaUser.getUsername());
        //jsonObj.addProperty("allowReceiveSms", autoReceiveSms);
        //jsonObj.addProperty("autoConvertSms", autoConvertSms);

//        String result = jsonObj;

        return jsonObj;
    }

    private JsonObject genGetUserV2(String username, UsersLumicare userInfo) {
        if(userInfo == null)
            userInfo = new UsersLumicare();

        JsonObject jsonObj = ReengCode.SUCCESSFUL.getOtpJsonObj();

        if (StringUtils.isNotEmpty(userInfo.getName())) {
            jsonObj.addProperty("name", userInfo.getName());
        }

//        jsonObj.addProperty("currOperator", userInfo.getCurrOperator());

        if (userInfo.getBirthday() != null) {
            jsonObj.addProperty("birthdayStr", ReengUtils.yyyyMMdd.get().format(userInfo.getBirthday()));
        }

        jsonObj.addProperty("gender", userInfo.getGender());

        jsonObj.addProperty("status", "Welcome!");

        UsersAvatar avatar = userInfoCollection.getLastAvatarByUname(username);
        if (avatar != null) {
            String avatar_url = appConfig.getCdnDomainUrl() + avatar.getPath() + "?timestamp=" + avatar.getLavatar();
            jsonObj.addProperty("avatar", avatar_url);
        }
        // default = 1 nhu hien tai: co nhan nhac tin ban be
        jsonObj.addProperty("birthday_reminder", 1);

        return jsonObj;
    }

    /**
     * - username - active - status - last_avatar - last_online - birthday -
     * birthdayStr - gender - perminsion
     */
    private JsonArray convertProfile2JsonArray(User user, UserInfo userInfo, List<Album> albums) {

        JsonArray ctArray = new JsonArray();
        if (user != null) {

            JsonObject obj = new JsonObject();
            obj.addProperty(ReengConstant.CONTACT_MSISDN, user.getUsername());
            obj.addProperty("currOperator", user.getCurrOperator());
            obj.addProperty("isCover", userInfo.getIsCover());
            int activeState = user.getActive();
            obj.addProperty(ReengConstant.CONTACT_STATE, activeState);

            if (activeState == ReengConstant.USER_ACTIVE) {
                if (ReengUtils.isNotEmpty(user.getStatus())) {
                    obj.addProperty(ReengConstant.CONTACT_STATUS, user.getStatus());
                }
                if (StringUtils.isNotBlank(user.getLavatar())) {
                    obj.addProperty(ReengConstant.CONTACT_LAVATAR, NumberUtils.toLong(user.getLavatar()));
                }

                if (user.getPermission() != null && user.getPermission() == 1) {
                    if (user.getBirthday() != null) {
                        obj.addProperty("birthday", user.getBirthday().getTime());
                        obj.addProperty("birthdayStr", ReengUtils.yyyyMMdd.get().format(user.getBirthday()));
                    }

                }
                obj.addProperty(ReengConstant.CONTACT_GENDER, user.getGender());
                if (user.getPermission() != null) {
                    obj.addProperty("permission", user.getPermission());
                }
                obj.addProperty("name", "");
                if (!StringUtils.isEmpty(user.getName())) {
                    obj.addProperty("name", user.getName());
                }
                obj.addProperty("client_Type", user.getClient_type());
                obj.addProperty("revision", user.getRevision());
                if (user.getDesktop() != null) {
                    obj.addProperty(ReengConstant.CONTACT_DESKTOP, user.getDesktop());
                }

                if (StringUtils.isNotEmpty(user.getE2e_prekey()) && !"MOCHA_UNKNOWN".equals(user.getE2e_prekey())) {
                    obj.addProperty(ReengConstant.CONTACT_PREKEYS, user.getE2e_prekey());
                }
            }

            //
            String cover = userInfo.getCover();
            if (StringUtils.isNotEmpty(cover)) {
                obj.addProperty("cover", cover);
            }
            obj.addProperty("coverSId", userInfo.getCoverSId());

            if (!CollectionUtils.isEmpty(albums)) {
                JsonArray albumArray = new JsonArray();

                for (Album album : albums) {
                    JsonObject jsonalbum = new JsonObject();
                    jsonalbum.addProperty("imageId", album.getImageId());
                    jsonalbum.addProperty("imageSId", album.getImageSId());
                    jsonalbum.addProperty("imageUrl", album.getImageUrl());
                    jsonalbum.addProperty("thumbUrl", album.getThumbUrl());
                    albumArray.add(jsonalbum);
                }
                obj.add("albums", albumArray);
            }

            ctArray.add(obj);
        }
        return ctArray;
    }



    private void sendEventConfig(String msisdn, String clientType, String desktop, String event) {
        boolean usingDesktop = ("1".equals(desktop));
        logger.info("|VIETTEL_DEBUG|CHECK_STATUS_EVENT|" + msisdn + ", status: " + usingDesktop);
        if (!usingDesktop) {
            return;
        }
        EventConfigTask task = new EventConfigTask(context, msisdn, clientType, event);
        SyncTaskHelper.getInstance().executeTask(task);

    }






    @GetMapping("/clear/all/cache")
    @ResponseBody
    public ResponseEntity<?> clearAllCache() {
        Set<String> strings = redisService.getRedisUICluster().keys("*");
        redisService.getRedisUICluster().delete(strings);
        return ResponseEntity.ok(strings);
    }

    @PostMapping("/lumicare/update-pushid")
    public ResponseEntity<?> lumicareUpdatePushId(
            HttpServletRequest request,
            @RequestParam String pushId
            ) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            UsersLumicare usersLumicare = lumicareService.getUserInfoLumicare(msisdn);
            String pushIdCache = usersLumicare.getPushId();

            if (pushIdCache != null && pushId.equals(pushIdCache)) {
                logger.warn("Đã có pushId này|msisdn: {}, pushId: {}", msisdn, pushIdCache);
                return ResponseEntity.ok().body(new ResponseDto("201", "Success"));
            }

            if (usersLumicareDao.updatePushId(msisdn, pushId)) {
                lumicareService.clearCacheUserLumicare(msisdn);

                logger.info("success|msisdn: {}, pushId: {}", msisdn, pushId);
                return ResponseEntity.ok().body(new ResponseDto("200", "Success"));
            }
        } catch (Exception e) {
            logger.error("msisdn: {}, pushId: {}, error: {}", msisdn, pushId, e.getMessage(), e);
        }
        return ResponseEntity.ok().body(new ResponseDto("500", "System error"));
    }
}
