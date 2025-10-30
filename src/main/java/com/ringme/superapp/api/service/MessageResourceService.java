package com.ringme.superapp.api.service;

import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@Log4j2
public class MessageResourceService {
    @Autowired
    private MessageSource messageSource;

    public String getMessage(String key, String language, String country) {
        try {
            if (StringUtils.isNotEmpty(language) && StringUtils.isNotEmpty(country)) {
                return messageSource.getMessage(key, null, new Locale(language, country));
            } else {
                return messageSource.getMessage(key, null, new Locale("en", country));
            }
        } catch (Exception e) {
            log.error("getMessage|Key|" + key + "|Lang|" + language + "|Country|" + country + "|Exception|" + e.getMessage(), e);
            return messageSource.getMessage(key, null, new Locale("en", "BI"));
        }
    }

    public String getMessage(String key, String language) {
        try {
            if (StringUtils.isNotEmpty(language)) {
                return messageSource.getMessage(key, null, new Locale(language, "BI"));
            } else {
                return messageSource.getMessage(key, null, new Locale("rn", "BI"));
            }
        } catch (Exception e) {
            log.error("getMessage|Key|" + key + "|Lang|" + language + "|Exception|" + e.getMessage(), e);
            return messageSource.getMessage(key, null, new Locale("rn", "BI"));
        }
    }
}
