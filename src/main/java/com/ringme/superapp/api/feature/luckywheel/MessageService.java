package com.ringme.superapp.api.feature.luckywheel;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.OASetupDao;
import com.ringme.superapp.api.dao.mysql.entity.OASetupEntity;
import com.ringme.superapp.api.utils.ReengConstant;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class MessageService {
    private static final Logger logger = LogManager.getLogger(MessageService.class);
    private static char[] numbersAndLetters = ("0123456789abcdefghijklmnopqrstuvwxyz" + "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ").toCharArray();
    private static Random randGen = new Random();

    @Autowired
    public AppConfig appConfig;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private OASetupDao oaSetupDao;
    private String blackList = "+67075688888|+67075511888|+67075699999";

    public void sendPlainTextToBoard(String msg) {
        Message message = new Message(msg.getBytes(), new MessageProperties());
        rabbitTemplate.send(appConfig.getLuckyWheelQueue(), message);
    }

    public void sendOA(String msisdn, String kakoakMsg) {
        if (blackList.contains(msisdn)) {
            logger.warn("Msisdn=" + msisdn + " in blacklist");
            return;
        }
        // check oa setup
        OASetupEntity oaSetupEntity = oaSetupDao.getOaSetup(msisdn, "lucky_spins");
        if (oaSetupEntity.getStatus().equals("1")) {
            Message oaMessage = makeOAWithoutDeepLink(msisdn, kakoakMsg);
            rabbitTemplate.send(appConfig.getBackEnd2ClientQueue(), oaMessage);
            logger.info("sendOA|Msisdn|" + msisdn + "|" + kakoakMsg);
        } else {
            logger.warn("sendOA|Msisdn|" + msisdn + "|Turn off oa");
        }
    }

    public void sentSMS(String msisdn, String smsBody) {
        if (blackList.contains(msisdn)) {
            logger.warn("Msisdn=" + msisdn + " in blacklist");
            return;
        }
        String msg = makeSmsMsg(msisdn, smsBody);

        MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
        rabbitTemplate.send(appConfig.getOTPQueue(), new Message(msg.getBytes(), prop));
    }

    private String makeSmsMsg(String username, String smsBody) {
        Map<String, Object> map = new HashMap<>();
        map.put(ReengConstant.SMS_OUT_FROM, "100");
        ArrayList<String> lsUser = new ArrayList<>();
        lsUser.add(username);
        map.put(ReengConstant.SMS_OUT_TO, lsUser);
        map.put(ReengConstant.SMS_OUT_CONTENT, smsBody);
        map.put(ReengConstant.SMS_OUT_SRC, "RESEND_OTP");
        return ReengUtils.toJson(map);
    }

    private Message makeOAWithoutDeepLink(String to, String content) {
        String oa_template = "<message id=\"__MESSAGE_ID__\" from=\"lucky_spins@offical.reeng/reeng\" to=\"__TO__@reeng/reeng\" type=\"offical\" subtype=\"__SUBTYPE__\"  expired=\"__EXPIRED__\"><body><![CDATA[__CONTENT__]]></body>" +
                "<name>Lucky Spins</name><officalname>Lucky Spins</officalname>" +
                "<avatar>__IMAGE__</avatar></message>";
        Calendar now = Calendar.getInstance();
        now.add(Calendar.DATE, 15);
        oa_template = oa_template.replace("__MESSAGE_ID__", randomString(10));
        oa_template = oa_template.replace("__TO__", to);
        oa_template = oa_template.replace("__SUBTYPE__", "text");
        oa_template = oa_template.replace("__EXPIRED__", now.getTimeInMillis() + "");
        oa_template = oa_template.replace("__CONTENT__", content);
        oa_template = oa_template.replace("__IMAGE__", appConfig.getLuckySpinIcon());
        return new Message(oa_template.getBytes(), new MessageProperties());
    }

    private String randomString(int length) {
        if (length < 1) {
            return null;
        }
        // Create a char buffer to put random letters and numbers in.
        char[] randBuffer = new char[length];
        for (int i = 0; i < randBuffer.length; i++) {
            randBuffer[i] = numbersAndLetters[randGen.nextInt(71)];
        }
        return new String(randBuffer);
    }

    public static void main(String[] args) {
        String oa_template = "<message id=\"__MESSAGE_ID__\" from=\"lucky_spins@offical.reeng/reeng\" to=\"__TO__@reeng/reeng\" type=\"offical\" subtype=\"__SUBTYPE__\"  expired=\"__EXPIRED__\"><body><![CDATA[__CONTENT__]]></body>" +
                "<name>Lucky Spins</name><officalname>Lucky Spins</officalname>" +
                "<avatar>http://freeapi.kakoak.tls.tl/timor158/medias/oa/2021/08/03/whats-app-image2021-08-03at115918-1627975137.jpeg</avatar></message>";
        Calendar now = Calendar.getInstance();
        now.add(Calendar.DATE, 15);
        oa_template = oa_template.replace("__MESSAGE_ID__", new MessageService().randomString(10));
        oa_template = oa_template.replace("__TO__", "+67076338666");
        oa_template = oa_template.replace("__SUBTYPE__", "text");
        oa_template = oa_template.replace("__EXPIRED__", now.getTimeInMillis() + "");
        oa_template = oa_template.replace("__CONTENT__", "TEST OA");
        System.out.println(oa_template);
    }

    private Message makeOAWithoutDeepLinkGame(String to, String content) {
        String oa_template = "<message id=\"__MESSAGE_ID__\" from=\"TimorGame@offical.reeng/reeng\" to=\"__TO__@reeng/reeng\" type=\"offical\" subtype=\"__SUBTYPE__\"  expired=\"__EXPIRED__\"><body><![CDATA[__CONTENT__]]></body>" +
                "<name>Timor Game</name><officalname>Timor Game</officalname>" +
                "<avatar>http://freeapi.kakoak.tls.tl/timor158/medias/oa/2023/10/14/911af7aa209e00b49f3d6fd2afa92564-1697242636.png</avatar></message>";
        Calendar now = Calendar.getInstance();
        now.add(Calendar.DATE, 15);
        oa_template = oa_template.replace("__MESSAGE_ID__", randomString(10));
        oa_template = oa_template.replace("__TO__", to);
        oa_template = oa_template.replace("__SUBTYPE__", "text");
        oa_template = oa_template.replace("__EXPIRED__", now.getTimeInMillis() + "");
        oa_template = oa_template.replace("__CONTENT__", content);
        return new Message(oa_template.getBytes(), new MessageProperties());
    }

    public void sendOAGame(String msisdn, String kakoakMsg) {
        if (blackList.contains(msisdn)) {
            logger.warn("Msisdn=|" + msisdn + " in blacklist");
            return;
        } // check oa setup
        OASetupEntity oaSetupEntity = oaSetupDao.getOaSetup(msisdn, "TimorGame");
        if (oaSetupEntity.getStatus().equals("1")) {
            logger.warn("Msisdn|" + msisdn + "|OA|TimorGame|Turn off oa");
            return;
        }
        Message oaMessage = makeOAWithoutDeepLinkGame(msisdn, kakoakMsg);
        rabbitTemplate.send(appConfig.getBackEnd2ClientQueue(), oaMessage);
    }
}
