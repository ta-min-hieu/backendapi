package com.ringme.superapp.api.controller;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.utils.ReengConstant;
import com.ringme.superapp.api.utils.ReengUtils;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/v1/push")
@Log4j2
public class PushMessageController {
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    public AppConfig appConfig;
    private static final String SMS_OTP_SRC = "RESEND_OTP";
    @Autowired
    AuthenticationService authService;

    @PostMapping("/message")
    public ResponseEntity<?> pushMessageSMS(HttpServletRequest request,
                                            @RequestParam("content") String content,
                                            @RequestParam("timestamp") long timestamp,
                                            @RequestParam("security") String security) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            long start = System.currentTimeMillis();
            log.info("pushMessageSMS|Msisdn|" + msisdn + "|Content|" + content + "|Timestamp|" + timestamp + "|Security|" + security);
            String md5_encrypt = ReengUtils.encryptMD5(msisdn + timestamp);
            if (!security.equals(md5_encrypt)) {
                log.error("pushMessageSMS|Not Authorized|Server|" + md5_encrypt + "|Client|" + security);
                jsonObject.addProperty("code", 403);
                jsonObject.addProperty("desc", "Not Authorized");
                return ResponseEntity.ok().body(jsonObject);
            }
            String msg = makeSms(msisdn, content);
            MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
            rabbitTemplate.send(appConfig.getOTPQueue(), new Message(msg.getBytes(), prop));
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            long proc = System.currentTimeMillis() - start;
            log.info("pushMessageSMS|Msisdn|" + msisdn + "|Content|" + content + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("pushMessageSMS|Msisdn|" + msisdn + "|Content|" + content + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "exception");
        }
        return ResponseEntity.ok().body(jsonObject);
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
}
