package com.ringme.superapp.api.utils;

import com.ringme.superapp.api.dao.mysql.LogDao;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.Inet4Address;
import java.util.Date;

public class LogUtils {

    private static final Logger appUerAction = LogManager.getLogger("appUserAction");

    public static void appUserActionCdr(String msisdn, String action, int amount, String subAction, String info) {
        String server = "s";
        try {
            server = Inet4Address.getLocalHost().getHostName();
        } catch (Exception e) {
        }
        String key = ReengUtils.getFormatYyyyMMddHHmmss.get().format(new Date()) + "|" + msisdn + "|" + server + "|"
                + action + "|" + amount + "|" + subAction + "|" + info;
        appUerAction.fatal(key);
    }
}
