package com.ringme.superapp.api.service;

import com.ringme.superapp.api.common.Helper;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.AccountLinkDao;
import com.ringme.superapp.api.dao.mysql.entity.UsersLumicare;
import com.ringme.superapp.api.dto.AccountLinkDto;
import com.ringme.superapp.api.dto.Response;
import com.ringme.superapp.api.service.lumicare.LumicareService;
import com.ringme.superapp.api.utils.ReengConstant;
import com.ringme.superapp.api.utils.ReengUtils;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Log4j2
@Service
public class AccountLinkServiceImpl implements AccountLinkService {
    @Autowired
    AccountLinkDao dao;
    @Autowired
    LumicareService lumicareService;
    @Autowired
    AppConfig appConfig;
    @Autowired
    RabbitTemplate rabbitTemplate;
    @Autowired
    private RedisService redisService;

    private static final String baseKeyGetOtp = "GET_OTP_ACCOUNT_LINK";
    private static final String baseKeyValidateOtp = "VALIDATE_OTP_ACCOUNT_LINK";

    @Override
    public List<AccountLinkDto> getAccountLinksByUsername() {
        String msisdn = Helper.getCurrentUsername();
        return dao.getListAccountLinkByMsisdn(msisdn);
    }

    @Override
    public List<AccountLinkDto> getAccountLinksByLinkedUsername() {
        String msisdn = Helper.getCurrentUsername();
        return dao.getListAccountLinkByLinkedUsername(msisdn);
    }

    @Override
    public Response changeAccountLinked(String linkedUsername) {
        String username = Helper.getCurrentUsername();
        try {
            if(!validateEqualPhoneNumber(username, linkedUsername)) {
                log.error("Invalid username: {}, linked username: {}", username, linkedUsername);
                return new Response(3, "Invalid username: " + username + ", linked username: " + linkedUsername);
            }

            List<AccountLinkDto> accountLinks = dao.getListAccountLinkByMsisdn(username);

            boolean exists = validateAccountLink(accountLinks, linkedUsername);

            if(!exists) {
                log.error("username: {}, linkedUsername {} invalid", username, linkedUsername);
                return new Response(1, "Linked username invalid");
            }

            UsersLumicare usersLumicare = lumicareService.getUserInfoLumicare(linkedUsername);
            String lumicareToken = lumicareService.generateJwtToken(linkedUsername, usersLumicare.getToken(), "lumicare");

            Map<String, Object> map = new HashMap<>();
            map.put("lumicareJwtToken", lumicareToken);
            map.put("token", usersLumicare.getToken());

            log.info("success username: {}, linkedUsername {}", username, linkedUsername);
            return new Response(200, "success", map);
        } catch (Exception e) {
            log.error("System error: {}, username: {}, linkedUsername: {}", e.getMessage(), username, linkedUsername, e);
        }
        return new Response(500, "System error");
    }

    @Override
    public Response removeAccountLinkOfUsername(String linkedUsername) {
        String username = Helper.getCurrentUsername();
        try {
            if(!validateEqualPhoneNumber(username, linkedUsername)) {
                log.error("Invalid username: {}, linked username: {}", username, linkedUsername);
                return new Response(3, "Invalid username: " + username + ", linked username: " + linkedUsername);
            }

            List<AccountLinkDto> accountLinks = dao.getListAccountLinkByMsisdn(username);
            boolean exists = validateAccountLink(accountLinks, linkedUsername);

            if (!exists) {
                log.error("username: {}, linkedUsername {} invalid", username, linkedUsername);
                return new Response(1, "Linked username invalid");
            }

            boolean rs = dao.remove(username, linkedUsername);

            if (!rs) {
                log.error("username: {}, linkedUsername {} invalid", username, linkedUsername);
                return new Response(2, "Don't remove the linked username from your account");
            }

            log.info("success username: {}, linkedUsername {}", username, linkedUsername);
            return new Response(200, "success");
        } catch (Exception e) {
            log.error("system error: {}, username: {}, linkedUsername: {}", e.getMessage(), username, linkedUsername, e);
        }
        return new Response(500, "System error");
    }

    @Override
    public Response removeAccountLinkOfLinkedUsername(String username) {
        String linkedUsername = Helper.getCurrentUsername();
        try {
            if(!validateEqualPhoneNumber(username, linkedUsername)) {
                log.error("Invalid username: {}, linked username: {}", username, linkedUsername);
                return new Response(3, "Invalid username: " + username + ", linked username: " + linkedUsername);
            }

            List<AccountLinkDto> accountLinks = dao.getListAccountLinkByLinkedUsername(linkedUsername);
            boolean exists = validateAccountLink(accountLinks, username);

            if (!exists) {
                log.error("username: {}, linkedUsername {} invalid", username, linkedUsername);
                return new Response(1, "Username invalid");
            }

            boolean rs = dao.remove(username, linkedUsername);

            if (!rs) {
                log.error("username: {}, linkedUsername {} invalid", username, linkedUsername);
                return new Response(2, "Don't remove the linked username from your account");
            }

            log.info("success username: {}, linkedUsername {}", username, linkedUsername);
            return new Response(200, "success");
        } catch (Exception e) {
            log.error("system error: {}, username: {}, linkedUsername: {}", e.getMessage(), username, linkedUsername, e);
        }
        return new Response(500, "System error");
    }

    @Override
    public Response getOtpToAddAccountLink(String linkedUsername) {
        String username = Helper.getCurrentUsername();
        try {
            if(!validateEqualPhoneNumber(username, linkedUsername)) {
                log.error("Invalid username: {}, linked username: {}", username, linkedUsername);
                return new Response(3, "The phone number already exists in your account");
            }

            long remainOTP = getRemainOTP(baseKeyGetOtp, username);
            if (remainOTP > Integer.parseInt(appConfig.get_OTP_REMAIN())) {
                log.warn("GEN_OTP_V31|{} - remainOTP({}) greater than {}", username, remainOTP, appConfig.get_OTP_REMAIN());
                return new Response(4, "Get too many otp" + remainOTP);
            }

            List<AccountLinkDto> accountLinks = dao.getListAccountLinkByMsisdn(username);
            boolean exists = validateAccountLink(accountLinks, linkedUsername);

            if (exists) {
                log.error("username: {}, linkedUsername {} is exist", username, linkedUsername);
                return new Response(1, "The phone number already exists in your account");
            }

            boolean lumitelRs = checkAddAccountLinkByLumitel(username, linkedUsername);

            if(!lumitelRs) {
                log.error("username: {}, linkedUsername {} invalid by lumitel", username, linkedUsername);
                return new Response(2, "This phone number is invalid by lumitel");
            }

            String otp = Helper.generateRandomNumbersString(6);
//            if(linkedUsername.equals("+25768723954") || linkedUsername.equals("+25768723959"))
//                otp = "190590";
            sendSms(linkedUsername, appConfig.getTmOtpSMSContent().replace("_OTP_", otp));

            redisService.getRedisUICluster().opsForValue().set("account-links-otp:" + username, otp, Duration.ofSeconds(60));

            log.info("success username: {}, linkedUsername {}, otp: {}", username, linkedUsername, otp);
            return new Response(200, "Success");
        } catch (Exception e) {
            log.error("system error: {}, username: {}, linkedUsername: {}", e.getMessage(), username, linkedUsername, e);
        }
        return new Response(500, "System error");
    }

    @Override
    public Response addAccountLink(String linkedUsername, String otp) {
        String username = Helper.getCurrentUsername();
        try {
            long remainOTPValidate = getRemainOTP(baseKeyValidateOtp, username);
            if (remainOTPValidate > 10) {
                log.warn("GEN_OTP_V31|{} - remainOTP({}) greater than {}", username, remainOTPValidate, 10);
                return new Response(4, "Validate too many otp" + remainOTPValidate);
            }

            if(!validateEqualPhoneNumber(username, linkedUsername)) {
                log.error("Invalid username: {}, linked username: {}", username, linkedUsername);
                return new Response(3, "Invalid username: " + username + ", linked username: " + linkedUsername);
            }

            Object otpValid = redisService.getRedisUICluster().opsForValue().get("account-links-otp:" + username);
            if(otpValid == null || !otpValid.equals(otp)) {
                log.error("Validate otp invalis otp: {}, otpVaild: {}", otp, otpValid);
                return new Response(5, "Invalid otp");
            }

            boolean rs = dao.insert(username, linkedUsername);
            if(!rs) {
                log.error("username: {}, linkedUsername {} insert failed", username, linkedUsername);
                return new Response(6, "Insert failed");
            }

            return new Response(200, "Success");
        } catch (Exception e) {
            log.error("system error: {}, username: {}, linkedUsername: {}", e.getMessage(), username, linkedUsername, e);
        }
        return new Response(500, "System error");
    }

    private boolean checkAddAccountLinkByLumitel(String username, String linkedUsername) {
        //todo call api lumitel and check
        return true;
    }

    private boolean validateAccountLink(List<AccountLinkDto> accountLinks, String linkedUsername) {
        return accountLinks.stream()
                .anyMatch(al -> linkedUsername.equals(al.getMsisdn()));
    }

    private void sendSms(String username, String content) {
        String msg = makeSms(username, content);

        MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
        rabbitTemplate.send(appConfig.getOTPQueue(), new Message(msg.getBytes(), prop));
    }

    private String makeSms(String username, String smsBody) {
        Map<String, Object> map = new HashMap<>();
        map.put(ReengConstant.SMS_OUT_FROM, "325");
        ArrayList<String> lsUser = new ArrayList<>();
        lsUser.add(username);
        map.put(ReengConstant.SMS_OUT_TO, lsUser);
        map.put(ReengConstant.SMS_OUT_CONTENT, smsBody);
        map.put(ReengConstant.SMS_OUT_SRC, "GENT_OPT");
        return ReengUtils.toJson(map);
    }

    private boolean validateEqualPhoneNumber(String username, String linkedUsername) {
        if(!Helper.validatePhoneNumber(username) || !Helper.validatePhoneNumber(linkedUsername)) {
            log.error("username: {}, linkedUsername {} is invalid format", username, linkedUsername);
            return false;
        }

        if(username.equals(linkedUsername)) {
            log.error("username: {}, linkedUsername {} is equal", username, linkedUsername);
            return false;
        }

        return true;
    }

    private long getRemainOTP(String baseKey, String username) {
        String key = baseKey + ":" + username;
        try {
            long result = redisService.getRedisUICluster().opsForValue().increment(key, 1);

            if (result == 1) {
                redisService.getRedisUICluster().expire(key, Integer.parseInt(appConfig.get_OTP_TIMEOUT()), TimeUnit.MINUTES);
            }

            return result;
        } catch (Exception e) {
            log.error("getRemainOTP|username|" + username + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }
}
