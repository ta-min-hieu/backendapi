package com.ringme.superapp.api.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.helper.RingmeAuthenticationUser;
import com.ringme.superapp.api.utils.ErrorExeption;
import com.ringme.superapp.api.utils.ErrorUtils;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Service
@Log4j2
public class LumitelSelfcareCallAPI {
    @Autowired
    private ErrorUtils errorUtils;
    @Autowired
    private Configuration4Burundi configuration4Burundi;
    @Autowired
    private RestTemplate restTemplate;

    public RestTemplate restTemplateWithTimeout() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(30_000);  // 10 giây cho kết nối
        factory.setReadTimeout(30_000);     // 10 giây cho phản hồi

        return new RestTemplate(factory);
    }

    //    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'sub-info:'+#msisdn+':'+#lang")
    public String getSubInfo(String msisdn, String lang) {
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "application/json");
            headers.set("Content-Type", "application/json");
            headers.set("language", lang);
            headers.set("x-isdn", msisdn);
            String appName = ((RingmeAuthenticationUser) SecurityContextHolder.getContext().getAuthentication()).getAppName();
            headers.set("x-client", appName);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            HttpEntity<String> entity = new HttpEntity<>(headers);
            String url = configuration4Burundi.getApi_subs_info_uri() + "?isdn=" + msisdn;
            log.info("msisdn: " + msisdn + ", request: " + entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));
            restTemplate = restTemplateWithTimeout();
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            long proc = System.currentTimeMillis() - start;
            log.info("msisdn: " + msisdn + ", response: " + response + ", ExecuteTime: " + proc);
            return response.getBody();
        } catch (HttpServerErrorException.InternalServerError e) {
            log.error("msisdn|" + msisdn + "|Internal error", e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.add("data", new JsonObject());
            return jsonObject.toString();
//            throw new ErrorExeption(jsonObject);
        } catch (ResourceAccessException e) {
            log.error("msisdn|" + msisdn + "|Timeout", e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.add("data", new JsonObject());
            return jsonObject.toString();
//            throw new ErrorExeption(jsonObject);
        } catch (Exception e) {
            log.error("msisdn" + msisdn + "|Exception|" + e.getMessage(), e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            return jsonObject.toString();
//            throw new ErrorExeption(jsonObject);
        }
    }

    //    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'list-data:'+#lang")
    public String getDataList(String lang, String msisdn, String appName) throws ErrorExeption {
        JsonObject jsonObject = new JsonObject();

        if (!"lumicare".equalsIgnoreCase(appName)) {
            return "{\"success\":true,\"message\":\"Success\",\"errorCode\":\"OK\",\"errors\":null,\"data\":[]}";
        }
        HttpEntity<String> entity = null;
        ResponseEntity<String> response = null;
        String url = configuration4Burundi.getApi_tel_service_data_uri();

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("x-client", appName);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            entity = new HttpEntity<>(headers);
            restTemplate = restTemplateWithTimeout();
            response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            return response.getBody();
        } catch (HttpServerErrorException.InternalServerError e) {
            log.info("msisdn: {}, Error: {}", msisdn, e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 500);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.add("data", new JsonArray());
            log.error("Internal error msisdn: {}, lang: {}, url: {}, entity: {}, response: {}, error: {}", msisdn, lang, url, entity, response, e.getMessage(), e);
            throw new ErrorExeption(jsonObject);
        } catch (ResourceAccessException e) {
            log.info("msisdn: {}, Error: {}", msisdn, e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 504);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.add("data", new JsonArray());
            log.info("Timeout msisdn: {}, lang: {}, url: {}, entity: {}, response: {}, error: {}", msisdn, lang, url, entity, response, e.getMessage(), e);
            throw new ErrorExeption(jsonObject);
        } catch (Exception e) {
            log.info("msisdn: {}, Error: {}", msisdn, e.getMessage(), e);
            log.error("Error msisdn: {}, lang: {}, url: {}, entity: {}, response: {}, error: {}", msisdn, lang, url, entity, response, e.getMessage(), e);
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonArray());
            throw new ErrorExeption(jsonObject);
        }
    }

    //    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'list-vas:'+#lang")
    public String getVasList(String lang, String msisdn, String appName) throws ErrorExeption {
        JsonObject jsonObject;
        ResponseEntity<String> response = null;
        HttpEntity<String> entity = null;
        if (!"lumicare".equalsIgnoreCase(appName)) {
            return "{\"success\":true,\"message\":\"Success\",\"errorCode\":\"OK\",\"errors\":null,\"data\":[]}";
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("x-client", appName);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            entity = new HttpEntity<>(headers);
            restTemplate = restTemplateWithTimeout();
            response = restTemplate.exchange(configuration4Burundi.getApi_tel_service_vas_uri(), HttpMethod.GET, entity, String.class);
            return response.getBody();
        } catch (HttpServerErrorException.InternalServerError e) {
            jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.addProperty("errorCode", "INTERNAL ERROR");
            jsonObject.add("data", new JsonArray());
            log.error("Token|Internal error| msisdn: {}, lang: {}, url: {}, entity: {}, response: {}, Error: {}", msisdn, lang, configuration4Burundi.getApi_tel_service_vas_uri(), entity, response, e.getMessage(), e);
            throw new ErrorExeption(jsonObject);
        } catch (ResourceAccessException e) {
            jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.add("data", new JsonArray());
            log.error("Msisdn|Token|Timeout msisdn: {}, lang: {}, url: {}, entity: {}, response: {}, Error: {}", msisdn, lang, configuration4Burundi.getApi_tel_service_vas_uri(), entity, response, e.getMessage(), e);
            throw new ErrorExeption(jsonObject);
        } catch (Exception e) {
            log.error("ERROR msisdn: {}, lang: {}, url: {}, entity: {}, response: {}, Exception: {}", msisdn, lang, configuration4Burundi.getApi_tel_service_vas_uri(), entity, response, e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonArray());
            throw new ErrorExeption(jsonObject);
        }
    }

    private String formatMsisdn(String msisdn) {
        msisdn = msisdn.replaceAll(" ", "");
        if (msisdn.startsWith("+257")) {
            msisdn = msisdn.replace("+257", "");
        }
        if (msisdn.startsWith("257") && msisdn.length() == 11) {
            msisdn = msisdn.replace("257", "");
        }
        return msisdn;
    }
}
