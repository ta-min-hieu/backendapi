package com.ringme.superapp.api.task;

import com.ringme.superapp.api.dao.mysql.OASetupDao;
import com.ringme.superapp.api.dao.mysql.entity.OASetupEntity;
import com.ringme.superapp.api.utils.RabbitMqUtils;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.context.WebApplicationContext;

public class EventConfigTask implements Runnable {
    private static final Logger logger = LogManager.getLogger(EventConfigTask.class);
    private RabbitMqUtils rabbitMqUtils;

    private String username;
    private String clientType;
    private String cmd;
    @Autowired
    private OASetupDao oaSetupDao;

    public EventConfigTask(WebApplicationContext context, String username, String clientType, String cmd) {
        this.username = username;
        this.clientType = clientType;
        this.cmd = cmd;
        this.rabbitMqUtils = context.getBean(RabbitMqUtils.class);
    }

    @Override
    public void run() {
        // check oa setup
        OASetupEntity oaSetupEntity = oaSetupDao.getOaSetup(username, "support");
        if (oaSetupEntity.getStatus().equals("1")) {
            String toResource = ReengUtils.isPlatformDesktop(clientType) ? ReengUtils.MOBILE_RESOURCE
                    : ReengUtils.DESKTOP_PLATFORM;
            StringBuilder builder = new StringBuilder();
            builder.append("<message timesend='").append(System.currentTimeMillis()).append("' ");
            builder.append("id='EVENT_").append(cmd).append("_").append(username).append("' ");
            builder.append("type='event' ");
            builder.append("subtype='config' ");
            builder.append("from='support@reeng/reeng' ");
            builder.append("to='").append(username).append("@reeng/" + toResource + "'>");
            builder.append("<cstate>1</cstate>");
            builder.append("<cdesktop>").append(1).append("</cdesktop>");
            builder.append("<key>").append(cmd).append("</key>");
            builder.append("</message>");


            rabbitMqUtils.sendMessage2Queue("backend2client", builder.toString());
            logger.info("|VIETTEL_DEBUG|EVENT|" + username + ", status: " + cmd);
        } else {
            logger.warn("EventConfigTask|Msisdn|" + username + "|Turn off oa");
        }
    }

}
