package com.ringme.superapp.api.service.payment;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.entity.UsersAvatar;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.utils.ReengConstant;
import com.ringme.superapp.api.utils.ReengUtils;
import com.ringme.superapp.api.utils.SecurityUtil;
import com.ringme.superapp.api.validator.PaymentValidator;
import lombok.extern.log4j.Log4j2;
import org.apache.http.client.utils.URIBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.Calendar;
import java.util.Date;

@Service
@Log4j2
public class MiniAppWebServiceImpl implements MiniAppWebService {

    @Autowired
    UserInfoService userInfoService;
    @Autowired
    AppConfig appConfig;
    @Autowired
    PaymentValidator paymentValidator;
    @Autowired
    RedisService redisService;
    @Autowired
    @Qualifier("passwordEncoderBcrypt")
    PasswordEncoder passwordEncoder;
    @Autowired
    MiniAppService miniAppService;

    @Override
    public ResponseDto login(String username, String password) {
        try {
            if(!paymentValidator.validatePhone(username)) {
                log.error("Phone number is invalid: {}", username);
                return new ResponseDto("402", "Phone number is invalid");
            }

            User user = userInfoService.getUserInfo(username);
            boolean rs = userInfoService.validatePassword(password, user.getPassword_web());

            if (!rs) {
                log.error("Invalid username or password| username: {}, password: {}, rs: {}, user: {}", username, password, rs, user);
                return new ResponseDto("400", "Invalid username or password");
            }

            String jwtKey = appConfig.getJwtSecretKey();
            Calendar cal = Calendar.getInstance();

            cal.add(Calendar.DATE, 1);
            String plainText = username + "@@" + cal.getTime().getTime() + "@@" + user.getToken();
            log.info("Plain Text: {}", plainText);
            String data = SecurityUtil.rsaEncrypt(plainText);

            String token = JWT.create()
                    .withSubject(username)
                    .withClaim("data", data)
                    .withExpiresAt(cal.getTime())
                    .sign(Algorithm.HMAC256(jwtKey));

            log.info("success| username: {}, token: {}, user: {}", username, token, user);
            return new ResponseDto("200", "Success", token);
        } catch (Exception e) {
            log.error("Exception: {}", e.getMessage(), e);
        }

        return new ResponseDto("500", "System error");
    }

    @Override
    public ResponseDto forgotPassword(String username, String password, String otp) {
        try {
            if(!paymentValidator.validatePhone(username)) {
                log.error("Phone number is invalid: {}", username);
                return new ResponseDto("402", "Phone number is invalid");
            }

            String redisKey = "otp-mini-app-web:" + username;
            Object otpObj = redisService.getRedisUICluster().opsForValue().get(redisKey);

            if(otpObj == null || !otpObj.toString().equals(otp)) {
                log.error("Invalid OTP| username: {}, otp: {}", username, otp);
                return new ResponseDto("400", "Invalid OTP");
            }

            if(!userInfoService.updatePasswordWeb4User(username, password)) {
                log.error("update password failed| username: {}, password: {}, otp: {}", username, password, otp);
                return new ResponseDto("600", "update password failed");
            }

            log.info("success| username: {}", username);
            return new ResponseDto("200", "Success");
        } catch (Exception e) {
            log.error("username: {}, password: {}, otp: {}, Exception: {}", username, password, otp, e.getMessage(), e);
        }
        return new ResponseDto("500", "System error");
    }

    @Override
    public ResponseDto store(User user, String avatarUpload, String otp) {
        try {
            String username = user.getUsername();
            if(!paymentValidator.validatePhone(username)) {
                log.error("Phone number is invalid: {}", username);
                return new ResponseDto("402", "Phone number is invalid");
            }

            String redisKey = "otp-mini-app-web:" + username;
            Object otpValid = redisService.getRedisUICluster().opsForValue().get(redisKey);

            if(otpValid == null || !otpValid.toString().equals(otp)) {
                log.error("Invalid OTP| username: {}, otp: {}", username, otp);
                return new ResponseDto("400", "Invalid OTP");
            }

            User userDb = userInfoService.getUserInfo(user.getUsername());
            if (user.getId() == null) {
                if (userDb != null && userDb.getPassword_web() != null && !userDb.getPassword_web().isEmpty()) {
                    log.error("User already exists| username: {}, otp: {}", username, otp);
                    return new ResponseDto("408", "User already exists");
                }
                if(userDb == null)
                    userDb = new User();

                userDb.setActive(ReengConstant.USER_REGISTER);
                userDb.setUsername(user.getUsername());
                userDb.setCreated_at(new Date());
                userDb.setUuid(ReengUtils.encryptMD5(user.getUsername() + ReengUtils.encryptMD5("viettel123")));
                userDb.setCountryCode("rn");
                userDb.setClient_type("web");
            } else
                userDb = userInfoService.getUserInfo(user.getUsername());

            userDb.setPassword(otp);
            userDb.setName(user.getName());
            userDb.setGender(user.getGender());
            userDb.setStatus("Welcome! mini app web");
//            userDb.setBirthday(new SimpleDateFormat("yyyy-MM-dd").parse(user.getBirthdayString()));
            userDb.setPassword_web(passwordEncoder.encode(user.getPassword_web()));

            log.info("user save: {}", userDb);
            userInfoService.store(userDb);

            return new ResponseDto("200", "Success");
        } catch (Exception e) {
            log.error("user: {}, Exception: {}", user, e.getMessage(), e);
        }
        return new ResponseDto("500", "System error");
    }

    @Override
    public ResponseDto openMiniApp(String msisdn, Integer miniappId, Integer partnerId) {
        try {
            User user = userInfoService.getUserInfo(msisdn);
            MiniApp miniApp = miniAppService.getMiniAppById(miniappId);
            Partner partner = miniAppService.getPartnerById(partnerId);
            String miniAppUrl = miniApp.getUrl();
            URL url = new URL(miniAppUrl);

            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DATE, 1);

            String token = JWT.create()
                    .withSubject(msisdn)
                    .withClaim("userid", msisdn)
                    .withClaim("domain", url.getHost())
                    .withClaim("pid", partnerId)
                    .withExpiresAt(cal.getTime())
                    .sign(Algorithm.HMAC256(partner.getToken() + appConfig.getSecPaymentKey()));

            String avatar = userInfoService.getAvatar(msisdn);

            URIBuilder builder = new URIBuilder(miniAppUrl);
            builder.addParameter("name", user.getName());
            builder.addParameter("avatar", avatar);
            builder.addParameter("userId", msisdn);
            builder.addParameter("language", "rn");
            builder.addParameter("token", token);

            String openMiniAppUrl = builder.build().toString();

            log.info("success| openMiniAppUrl: {}", openMiniAppUrl);
            return new ResponseDto("200", "Success", openMiniAppUrl);
        } catch (Exception e) {
            log.error("Exception: {}", e.getMessage(), e);
        }
        return new ResponseDto("500", "System error");
    }
}
