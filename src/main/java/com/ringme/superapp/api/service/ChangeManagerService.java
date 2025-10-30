package com.ringme.superapp.api.service;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.collections.map.HashedMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class ChangeManagerService {

    private static final Logger logger = LogManager.getLogger(ChangeManagerService.class);
    @Autowired
    AppConfig appConfig;
	@Autowired
    private RabbitTemplate rabbitTemplate;

    public static final String state = "state";
    public static final String status = "status";
    public static final String lavatar = "lavatar";
    public static final String birthday = "birthday";
    public static final String gender = "gender";
    public static final String permission = "permission";
    public static final String name = "name";

    public void addChangeInfo(String msisdn, String action, String value, String stamp) {

        Map<String, Object> map = new HashMap<String, Object>();
        map.put("msisdn", msisdn);
        map.put("action", action);
        map.put("value", value);
        map.put("stamp", stamp);
        String content = ReengUtils.toJson(map);

        Message message = new Message(content.getBytes(), new MessageProperties());

        rabbitTemplate.send(appConfig.getChangeInfoQueue(), message);

        if (!action.equalsIgnoreCase(state)) {
            Map<String, Object> map2 = new HashedMap();
            map2.put("msisdn", msisdn);
            map2.put("from", "api");
            Map<String, Object> map3 = new HashedMap();
            map3.put(action, value);

            map2.put("info", map3);
            content = ReengUtils.toJson(map2);
            message = new Message(content.getBytes(), new MessageProperties());
            rabbitTemplate.send(appConfig.getBcUpdateQueue(), message);
        }

        logger.info("[ADD_CHANGE_INFO]|" + msisdn + "|content=" + content);
    }

}
