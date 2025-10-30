package com.ringme.superapp.api.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.common.Helper;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mongo.entity.UsersAvatar;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dto.Album;
import com.ringme.superapp.api.dto.UserInfo;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengConstant;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestTemplate;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;

@Service
public class UserInfoService {

    private static final Logger logger = LogManager.getLogger(UserInfoService.class);
    @Autowired
    RestTemplate restTemplate;

    @Autowired
    private UsersDao userDao;

    @Autowired
    private AppConfig config;

    @Autowired
    @Qualifier("redisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private LogKpiService logKpiService;

    @Autowired
    LumitelSelfcareCallAPI selfCareService;

    @Autowired
    @Qualifier("passwordEncoderBcrypt")
    private PasswordEncoder passwordEncoder;

    @Autowired
    public UserInfoCollection userInfoCollection;
    String[] covers = new String[]{"http://hlvip2.kakoak.tls.tl/hlkakoak77/media1/profile_v2/cover/cover_1.jpg"};

    String[] coverSIds = new String[]{"7"};

    public void updateNameBirthdayGender(String username, String name, Date birthday, Integer gender, String status) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
        map.add("user", username);
        map.add("name", name);
//		map.add("birthday", String.valueOf(birthday.getTime()));
//		map.add("gender", String.valueOf(gender));
        map.add("status", status);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);


        try {
            logger.info("call api: {}", config.getUpdateNameBirthdayGenderServiceUrl());
            restTemplate.postForObject(config.getUpdateNameBirthdayGenderServiceUrl(), request, String.class);
        } catch (Exception ex) {
            logger.error("call-api-ex: {}", username, ex);
        }
    }

    public void updateAvatarInfo(String user, long lastAvatar) {

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("user", user);
        map.add("avatar", String.valueOf(lastAvatar));

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);
        String rs = restTemplate.postForObject(config.getUpdateAvatarInfoServiceUrl(), request, String.class);
        logger.info("update avatar: {}, lavatar: {}, result: {}", user, lastAvatar, rs);
    }

    /**
     * - username - active - status - last_avatar - last_online - birthday -
     * birthdayStr - gender - perminsion
     *
     * @param msisdn
     * @return
     */
    public User getUserInfo(String msisdn) {
        logger.info("[RINGME] call microservice get-user-info: {}", msisdn);
        if (StringUtils.isEmpty(msisdn)) {
            logger.info("[RINGME] call microservice get-user-info: msisdn is empty");
            return null;
        }
        User user = null;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
        map.add("user", msisdn);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);


        try {
            user = restTemplate.postForObject(config.getUserInfoServiceUrl(), request, User.class);
            if (user == null) {
                logger.info("[RINGME] call microservice get-user-info: {} is null", msisdn);
                return null;
            }
        } catch (Exception ex) {
            logger.error("call-api-ex: {}", msisdn, ex);
        }

        return user;
    }

    public String updateUserInfoWhereActiveToken(String msisdn, String active) {
        logger.info("[RINGME] call microservice update-user-info-active-token: {}", msisdn);
        if (StringUtils.isEmpty(msisdn)) {
            logger.info("[RINGME] call microservice update-user-info-active-token: msisdn is empty");
            return "ERROR1";
        }
        String token = Helper.generateRandomNumbersString(26);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("user", msisdn);
        map.add("active", active);
        map.add("token", token);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        try {
            restTemplate.postForObject(config.getUserInfoServiceUrlUpdateActiveToken(), request, User.class);
            return token;
        } catch (Exception ex) {
            logger.error("call-api-ex: {}", msisdn, ex);
        }
        return "ERROR2";
    }

    public void updateIncreaseActiveCount(String msisdn) {
        logger.info("[RINGME] call microservice updateIncreaseActiveCount: {}", msisdn);
        if (StringUtils.isEmpty(msisdn)) {
            logger.info("[RINGME] call microservice updateIncreaseActiveCount: msisdn is empty");
            return ;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("user", msisdn);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        try {
            restTemplate.postForObject(config.getUserInfoServiceUrlUpdateIncreaseActiveCount(), request, User.class);
        } catch (Exception ex) {
            logger.error("call-api-ex: {}", msisdn, ex);
        }
    }

    public UserInfo getProfileRes(String msisdn) {
        // TODO: CONVERT_NUMBER
        String u_ = ReengUtils.convertNumberold2new(msisdn);
//		String key = String.format(KEY_USER_RES, u_);
        UserInfo userInfo = new UserInfo();

        String cover = "";
        String coverSId = "";
        List<Album> lsAlbum = new ArrayList<Album>();

        int isCover = 1;
        cover = covers[0];
//        if (StringUtils.isEmpty(cover)) {
//            isCover = 0;
//            try {
//                String last = StringUtils.right(msisdn, 1);
//                int id = Integer.parseInt(last);
//                cover = covers[id];
//
//                coverSId = coverSIds[id];
//            } catch (Exception e) {
//                logger.error("ex ", e);
//                try {
//                    cover = covers[1];
//                    coverSId = coverSIds[1];
//                } catch (Exception ex) {
//                    logger.error("ex ", ex);
//                }
//            }
//        }
        userInfo.setCoverSId(coverSId);
        userInfo.setCover(cover);
        userInfo.setIsCover(isCover);
        userInfo.setAlbums(lsAlbum);
        UsersAvatar usersAvatar = userInfoCollection.getLastAvatarByUname(u_);
        if (usersAvatar != null) {
            userInfo.setAvatar(config.getCdnDomainUrl() + usersAvatar.getPath() + "?timestamp=" + usersAvatar.getLavatar());
        }
        return userInfo;

    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'reviewer:' + #msisdn")
    public void clearCacheReviewUser(String msisdn) {
    }

    public void clearAllCacheReviewUser() {
        String pattern = "rc24h::reviewer*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'reviewer:' + #msisdn")
    public boolean isReviewUser(String msisdn) {
        return userDao.isReviewUser(msisdn);
    }

    public boolean storeUserHandler(String username, String client_type, String os_version, String device_name, String revision, String app_version, String countryCode,
                                    String SALT_KEY, long start, String transaction, String code) throws ParseException {
        String defaultStatus = "Welcome!";
        String language = "en";
        long CODE_EXP_TIME_S = 5 * 60;// 30' ->> 60s

        User existedUser = userDao.getExistedUser(username);
        Date codeExp = new Date(System.currentTimeMillis() + 1000 * CODE_EXP_TIME_S);

        // update DB
        String uuid = ReengUtils.encryptMD5(username + ReengUtils.encryptMD5(SALT_KEY));

        if (existedUser != null) {
            if (existedUser.getActive() == 4) {
                logger.info("GEN_OTP_V31|" + username + "|You are blocked by admin");
                long proc = System.currentTimeMillis();
                logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "BLOCKED: " + username, transaction);
                return false;
            }
            if (existedUser.getActive() == 0) {
                if (!userDao.updateOTP4User(username, code, codeExp, true)) {
                    long proc = System.currentTimeMillis();
                    logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "INTERNAL_ERROR: " + username, transaction);
                    return false;
                }
                userInfoCollection.updateOtpOfUser(username, code, codeExp, true);
            } else {
                if (!userDao.updateOTP4User(username, code, codeExp, false)) {
                    long proc = System.currentTimeMillis();
                    logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "INTERNAL_ERROR: " + username, transaction);
                    return false;
                }
                userInfoCollection.updateOtpOfUser(username, code, codeExp, false);
            }
        } else {
            Date now = new Date();
            User user = new User(username);
            user.setActive(ReengConstant.USER_REGISTER);// 0
            user.setPassword(code);
            user.setPassword_expired(codeExp);
            user.setClient_type(client_type);
            user.setRevision(revision);
            user.setDeviceName(device_name);
            user.setApp_version(app_version);
            user.setOs_version(os_version);
            user.setStatus(defaultStatus);
            user.setCountryCode(countryCode);
            user.setUuid(uuid);
            user.setLast_login(now);
            user.setCreated_at(now);
            user.setActive_count(0);
            // get user info
            int is_birthday_null = 0;
            if ("BI".equalsIgnoreCase(ReengUtils.getRegionCodeForNumber(username))) {
                String userInfo = selfCareService.getSubInfo(username, language);
                JsonObject subInfo = JsonParser.parseString(userInfo).getAsJsonObject();
                String success = subInfo.get("success").getAsString();
                if (success.equals("true")) {
                    JsonObject data = subInfo.get("data").getAsJsonObject();
                    String name = data.get("custName").getAsString();
                    String gender = data.get("gender").getAsString();
                    String birthday = data.get("birthDate").getAsString();
                    int gender_ = 0;
                    if (gender.equals("Male")) {
                        gender_ = 1;
                    }
                    user.setName(name);
                    user.setGender(gender_);
                    user.setBirthday(new SimpleDateFormat("yyyy-MM-dd").parse(birthday));
                    is_birthday_null = 1;
                } else {
                    user.setBirthday(new SimpleDateFormat("yyyy-MM-dd").parse(config.getDefaultBirthday()));
                    logger.info("GEN_OTP_V31|BCCS Info|" + username + "|NULL");
                }
            }
            if (!userDao.insertNewUserV23(user, is_birthday_null)) {
                long proc = System.currentTimeMillis();
                logKpiService.pushLogKpi(LogKpiService.LOG_GEN_OTP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "INTERNAL_ERROR: " + username, transaction);
                return false;
            }
            userInfoCollection.save(user);
        }

        return true;
    }

    public String encodePassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    public boolean validatePassword(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    public boolean updatePasswordWeb4User(String username, String passwordWeb) {
        String passwordWebEncode = passwordEncoder.encode(passwordWeb);

        userInfoCollection.updatePasswordWebOfUser(username, passwordWebEncode);

        boolean rs = userDao.updatePasswordWeb4User(username, passwordWebEncode);

        clearCacheUserInfo(username);

        return rs;
    }

    public void clearCacheUserInfo(String username) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
            map.add("user", username);

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);

            restTemplate.postForObject(config.getClearCacheUserInfoServiceUrl(), request, User.class);
        } catch (Exception ex) {
            logger.error("call-api-ex: {}", username, ex);
        }
    }

    public void store(User user) {
        if(user.getId() == null) {
            userInfoCollection.save(user);
            userDao.insertNewUserV23(user, 0);
        } else {
            userInfoCollection.update(user);
            userDao.updateUserInfo(user.getUsername(), user.getName(), user.getGender(), user.getBirthday(), "", user.getPassword_web());
        }

        clearCacheUserInfo(user.getUsername());
    }

    public String getAvatar(String msisdn) {
        UsersAvatar usersAvatar = userInfoCollection.getLastAvatarByUname(msisdn);
        if (usersAvatar != null)
            return config.getCdnDomainUrl() + usersAvatar.getPath() + "?timestamp=" + usersAvatar.getLavatar();

        return "";
    }

    public User newUserMyLumitel(String username, String client_type, String os_version, String device_name, String revision, String app_version, String countryCode, String code, String deviceId, String languageCode) throws ParseException {
        Date now = new Date();
        User user = new User(username);
        user.setActive(ReengConstant.USER_REGISTER);// 0
        user.setPassword(code);
        user.setClient_type(client_type);
        user.setRevision(revision);
        user.setDeviceName(device_name);
        user.setApp_version(app_version);
        user.setOs_version(os_version);
        user.setCountryCode(countryCode);
        user.setLast_login(now);
        user.setCreated_at(now);
        user.setDevice_id(deviceId);
        user.setLanguageCode(languageCode);

        return user;
    }
}
