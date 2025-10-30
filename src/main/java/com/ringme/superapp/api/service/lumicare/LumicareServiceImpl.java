package com.ringme.superapp.api.service.lumicare;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.common.Helper;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.UsersLumicareDao;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.UsersLumicare;
import com.ringme.superapp.api.dto.response.ResponseV2;
import com.ringme.superapp.api.service.LumitelSelfcareCallAPI;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.utils.ReengUtils;
import com.ringme.superapp.api.utils.SecurityUtil;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.UUID;

@Log4j2
@Service
public class LumicareServiceImpl implements LumicareService {
    @Autowired
    UserInfoService userInfoService;
    @Autowired
    UsersLumicareDao dao;
    @Autowired
    AppConfig config;
    @Autowired
    RestTemplate restTemplate;
    @Autowired
    LumitelSelfcareCallAPI selfCareService;

    @Override
    public ResponseV2 loginLumicareByLumitelAcc(String msisdn, long timestamp, String security) {
        String securityValid = null;
        try {
            if (!msisdn.startsWith("+"))
                msisdn = "+" + msisdn;

            User user = userInfoService.getUserInfo(msisdn);
            if (user == null) {
                log.error("User mylumitel not found| msisdn: {}, timestamp: {}, security: {}", msisdn, timestamp, security);
                return new ResponseV2(404, "User not found", null);
            }

            String myLumitelToken = user.getToken();
            String paramCheck = myLumitelToken + timestamp;
            securityValid = SecurityUtil.md5Encrypt(paramCheck);
            if (securityValid == null || !securityValid.equals(security)) {
                log.error("Security invalid| msisdn: {}, timestamp: {}, security: {}, securityValid: {}, paramCheck: {}", msisdn, timestamp, security, securityValid, paramCheck);
                return new ResponseV2(403, "Security invalid", null);
            }

            user.setName(null);
            UsersLumicare usersLumicare = storeUserLumicareHandler(user);
            if(usersLumicare == null) {
                log.error("Store user lumicare fail| msisdn: {}, timestamp: {}, security: {}, securityValid: {}", msisdn, timestamp, security, securityValid);
                return new ResponseV2(400, "Store user fail", null);
            }

            String lumicareToken = usersLumicare.getToken();

            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("msisdn", msisdn);
            jsonObject.addProperty("lumicareToken", lumicareToken);
            jsonObject.addProperty("jwtToken", generateJwtToken(msisdn, lumicareToken, "lumicare"));

            log.info("Success|msisdn: {}", msisdn);
            return new ResponseV2(200, "Success", jsonObject);
        } catch (Exception e) {
            log.error("System error| msisdn: {}, timestamp: {}, security: {}, securityValid: {}", msisdn, timestamp, security, securityValid, e);
        }

        return new ResponseV2(500, "System error", null);
    }

    @Override
    public ResponseV2 loginMyLumitelByLumicareAcc(String msisdn, long timestamp, String security, String client_type, String os_version,
                                                  String device_name, String revision, String app_version, String countryCode) {
        String securityValid = null;
        try {
            if (!msisdn.startsWith("+"))
                msisdn = "+" + msisdn;

            UsersLumicare userLumicare = getUserInfoLumicare(msisdn);
            if (userLumicare == null) {
                log.error("User lumicare not found| msisdn: {}, timestamp: {}, security: {}, client_type: {}, os_version: {}, device_name: {}, revision: {}, app_version: {}, countryCode: {}",
                        msisdn, timestamp, security, client_type, os_version, device_name, revision, app_version, countryCode);
                return new ResponseV2(404, "User not found", null);
            }

            String lumicareToken = userLumicare.getToken();
            String paramCheck = lumicareToken + timestamp;
            securityValid = SecurityUtil.md5Encrypt(paramCheck);
            if (securityValid == null || !securityValid.equals(security)) {
                log.error("Security invalid| msisdn: {}, timestamp: {}, security: {}, securityValid: {}, client_type: {}, os_version: {}, device_name: {}, revision: {}, app_version: {}, countryCode: {}, paramCheck: {}",
                        msisdn, timestamp, security, securityValid, client_type, os_version, device_name, revision, app_version, countryCode, paramCheck);
                return new ResponseV2(403, "Security invalid", null);
            }

            User user = storeUserMyLumitelHandler(userLumicare, client_type, os_version, device_name, revision, app_version, countryCode);
            if(user == null) {
                log.error("Store user mylumitel fail| msisdn: {}, timestamp: {}, security: {}, securityValid: {}, client_type: {}, os_version: {}, device_name: {}, revision: {}, app_version: {}, countryCode: {}",
                        msisdn, timestamp, security, securityValid, client_type, os_version, device_name, revision, app_version, countryCode);
                return new ResponseV2(400, "Store user fail", null);
            }

            String myLumitelToken = user.getToken();

            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("msisdn", msisdn);
            jsonObject.addProperty("otp", user.getPassword());
            jsonObject.addProperty("myLumitelToken", myLumitelToken);
            jsonObject.addProperty("jwtToken", generateJwtToken(msisdn, myLumitelToken, "myLumitel"));

            log.info("Success|msisdn: {}", msisdn);
            return new ResponseV2(200, "Success", jsonObject);
        } catch (Exception e) {
            log.error("System error| msisdn: {}, timestamp: {}, security: {}, securityValid: {}", msisdn, timestamp, security, securityValid, e);
        }

        return new ResponseV2(500, "System error", null);
    }

    @Override
    public UsersLumicare storeUserLumicareHandler(User user) {
        try {
            String msisdn = user.getUsername();
            if (!msisdn.startsWith("+"))
                msisdn = "+" + msisdn;

            UsersLumicare usersLumicare = new UsersLumicare(user, UUID.randomUUID().toString().replace("-", ""));

            String name = user.getName();
            User userMyLumitel = null;

            if(name == null || name.isEmpty() || name.equals("No name"))
                userMyLumitel = userInfoService.getUserInfo(user.getUsername());

            if ("BI".equalsIgnoreCase(ReengUtils.getRegionCodeForNumber(msisdn))) {
                String userInfo = selfCareService.getSubInfo(msisdn, user.getLanguageCode());
                JsonObject subInfo = JsonParser.parseString(userInfo).getAsJsonObject();
                String success = subInfo.get("success").getAsString();
                if (success.equals("true")) {
                    JsonObject data = subInfo.get("data").getAsJsonObject();
                    if(name == null || name.isEmpty() || name.equals("No name"))
                        name = data.get("custName").getAsString();
                    String gender = data.get("gender").getAsString();
                    String birthday = data.get("birthDate").getAsString();
                    int gender_ = 0;
                    if (gender.equals("Male")) {
                        gender_ = 1;
                    }
                    usersLumicare.setName(name);
                    usersLumicare.setGender(gender_);
                    usersLumicare.setBirthday(new SimpleDateFormat("yyyy-MM-dd").parse(birthday));
                } else
                    usersLumicare.setBirthday(new SimpleDateFormat("yyyy-MM-dd").parse(config.getDefaultBirthday()));
            }

            if(userMyLumitel != null && userMyLumitel.getName() != null && !userMyLumitel.getName().isEmpty())
                usersLumicare.setName(userMyLumitel.getName());

            if (getUserInfoLumicare(msisdn) == null)
                dao.insertNewUserLumicare(usersLumicare);
            else
                dao.updateUserLumicare(usersLumicare);

            clearCacheUserLumicare(msisdn);
            return usersLumicare;
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage(), e);
        }

        return null;
    }

    private User storeUserMyLumitelHandler(UsersLumicare userLumicare, String client_type, String os_version,
                                           String device_name, String revision, String app_version, String countryCode) {
        try {
            String msisdn = userLumicare.getUsername();
            if (!msisdn.startsWith("+"))
                msisdn = "+" + msisdn;
            String transaction = UUID.randomUUID().toString();
            String SALT_KEY = "viettel123";
            long start = System.currentTimeMillis();
            String code = ReengUtils.genCode(100000, 999999);
            if(!userInfoService.storeUserHandler(msisdn, client_type, os_version, device_name, revision, app_version, countryCode, SALT_KEY, start, transaction, code))
                return null;

            userInfoService.updateUserInfoWhereActiveToken(msisdn, "1");

            return userInfoService.getUserInfo(msisdn) ;
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage(), e);
        }
        
        return null;
    }

    public String generateJwtToken(String msisdn, String token, String appName) throws Exception {
        String jwtKey = config.getJwtSecretKey();
        Calendar cal = Calendar.getInstance();

        cal.add(Calendar.MINUTE, config.getJwtExpireDuration());
        String plainText = msisdn + "@@" + cal.getTime().getTime() + "@@" + token;
        log.info("Plain Text: {}", plainText);
        String data = SecurityUtil.rsaEncrypt(plainText);

        return JWT.create()
                .withSubject(msisdn)
                .withClaim("data", data)
                .withClaim("app", appName)
                .withExpiresAt(cal.getTime())
                .sign(Algorithm.HMAC256(jwtKey));
    }

    @Override
    public UsersLumicare getUserInfoLumicare(String msisdn) {
        UsersLumicare user = null;

        try {
            log.info("[RINGME] call microservice get-user-info-lumicare: {}", msisdn);
            if (StringUtils.isEmpty(msisdn)) {
                log.info("[RINGME] call microservice get-user-info-lumicare: msisdn is empty");
                return null;
            }
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
            map.add("user", msisdn);

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);

            user = restTemplate.postForObject(config.getUserInfoLumicareServiceUrl(), request, UsersLumicare.class);
            if (user == null) {
                log.info("[RINGME] call microservice get-user-info-lumicare: {} is null", msisdn);
                return null;
            }
        } catch (Exception ex) {
            log.error("call-api-ex: {}", msisdn, ex);
        }

        return user;
    }

    @Override
    public void clearCacheUserLumicare(String msisdn) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
        map.add("user", msisdn);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);

        try {
            restTemplate.postForObject(config.getClearCacheUserInfoLumicareServiceUrl(), request, User.class);
        } catch (Exception ex) {
            log.error("call-api-ex: {}", msisdn, ex);
        }
    }
}
