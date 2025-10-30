package com.ringme.superapp.api.utils;

import com.ringme.superapp.api.service.MessageResourceService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Log4j2
@Component
public class ErrorUtils {
    @Autowired
    private MessageResourceService resourceService;


    public String getErrorDesc(String server, int errorCode, String lang) {
        String key = "error.desc." + errorCode;
        return "[" + server + errorCode + "] " + resourceService.getMessage(key, lang);
    }

    public String getErrorDesc(String server, String errorCode, String lang) {
        String key = "error.desc." + errorCode;
        return "[" + server + errorCode + "] " + resourceService.getMessage(key, lang);
    }

    public String getErrorDesc(String key, String lang) {
        try {
            lang = lang.toLowerCase();
            return resourceService.getMessage(key, lang, "BI");
        } catch (Exception e) {
            log.error("getErrorDesc|Key|" + key + "|Lang|" + lang + "|Exception|" + e.getMessage());
            return resourceService.getMessage(key, "en", "BI");
        }
    }
}
