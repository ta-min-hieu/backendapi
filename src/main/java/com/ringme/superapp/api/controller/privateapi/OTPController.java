package com.ringme.superapp.api.controller.privateapi;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengConstant;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;


@Controller
public class OTPController {
    private Logger logger = LogManager.getLogger(OTPController.class);

    @Autowired
    private UsersDao userDao;

    @Autowired
    public UserInfoCollection userInfoCollection;

    @Autowired
    public AppConfig timorCfg;
    public static final long CODE_EXP_TIME_S = 30 * 60;// 30'
    @Autowired
    private RabbitTemplate rabbitTemplate;

    @RequestMapping(value = "privateapi/resendotp", method = RequestMethod.POST, produces = "application/text;charset=utf-8")
    @ResponseBody
    public JsonObject resendOTP(@RequestParam("username") String username) {
        logger.info("[PRIVATE_API] Request resend otp: " + username);
        String countryCode = ReengUtils.getRegionCodeForNumber(username.trim());
        String code = "135791";
        try {
            code = ReengUtils.genCode(100000, 999999);
        } catch (Exception e) {
            e.printStackTrace();
        }

        //TODO set default


        if ("0975521229".equals(username)) {
            code = "135791";
        }

        if ("VN".equalsIgnoreCase(countryCode) || "+67075603628,+67075360186,+67075511470,+67075526001".indexOf(username) != -1) {
            code = "190590";
        }
        Date codeExp = new Date(System.currentTimeMillis() + 1000 * CODE_EXP_TIME_S);

        User existedUser = userDao.getExistedUser(username);
        if (existedUser != null) {
            if (existedUser.getActive() == 0) {
                if (!userDao.updateOTP4User(username, code, codeExp, true)) {
                    return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
                }
                userInfoCollection.updateOtpOfUser(username, code, codeExp, true);
            } else {
                if (!userDao.updateOTP4User(username, code, codeExp, false)) {
                    return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
                }
                userInfoCollection.updateOtpOfUser(username, code, codeExp, false);
            }


            String smsBody = generateOTPBody(username, code);

            logger.info("[PRIVATE_API] resend otp with SMS_BODY: " + smsBody);

            String msg = makeSmsKakoak(username, smsBody);

            MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
            rabbitTemplate.send(timorCfg.getOTPQueue(), new Message(msg.getBytes(), prop));
        } else {
            logger.info("[PRIVATE_API] resend otp: " + username + " is not exist");
        }

        logger.info("[PRIVATE_API] resend otp: " + username + " success");

        return ReengCode.SUCCESSFUL.getOtpJsonObj();


    }

    private String generateOTPBody(String msisdn, String otp) {

        return (timorCfg.getTmOtpSMSContent() + " " + otp);
    }

    private String makeSmsKakoak(String username, String smsBody) {
        Map<String, Object> map = new HashMap<>();
        map.put(ReengConstant.SMS_OUT_FROM, "325");
        ArrayList<String> lsUser = new ArrayList<>();
        lsUser.add(username);
        map.put(ReengConstant.SMS_OUT_TO, lsUser);
        map.put(ReengConstant.SMS_OUT_CONTENT, smsBody);
        map.put(ReengConstant.SMS_OUT_SRC, "RESEND_OTP");
        return ReengUtils.toJson(map);
    }
}
