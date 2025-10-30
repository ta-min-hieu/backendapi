package com.ringme.superapp.api.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.HomeService;
import com.ringme.superapp.api.utils.ReengCode;
import lombok.extern.log4j.Log4j2;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@RestController
@Log4j2
public class HomePageController {
    private static final Logger homeLogin = LogManager.getLogger("homeLogin");
    private static final Logger regVasLog = LogManager.getLogger("regVasLog");
    private static final Logger selfcareLog = LogManager.getLogger("selfcareLog");
    private static final Logger topupLog = LogManager.getLogger("topupLog");
    @Autowired
    private HomeService homeService;
    @Autowired
    private AuthenticationService authService;

    @RequestMapping(value = "/homepage/get/list", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject getHomePageCategory(
            @RequestParam(value = "language", defaultValue = "rn") String language,
            HttpServletRequest request
    ) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        try {
            log.info("getHomePageCategory|Msisdn|" + msisdn + "|Start");
            // check authen
//            if (StringUtils.isNotEmpty(security)) {
//                authService.checkAuthenV2("getListGameCategory", secApi, timestamp, security, msisdn);
//            }
            JsonArray jsonElements = homeService.getHomePage();
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            jsonObject.add("data", jsonElements);
            long proc = System.currentTimeMillis() - start;
            log.info("getHomePageCategory|Msisdn|" + msisdn + "|Lang|" + language + "|ExecuteTime|" + proc);

            // write log action
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String logInfo = time + "|" + msisdn + "|HOME-LOGIN";
            homeLogin.info(logInfo);
        } catch (Exception e) {
            log.error("getHomePageCategory|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "fail");
            jsonObject.add("data", null);
        }
        return jsonObject;
    }

    @RequestMapping(value = {"/homepage/function/list"}, method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject getFunctionCategory(HttpServletRequest httpServletRequest) {
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(httpServletRequest);
        try {

            JsonArray jsonElements = homeService.getApprovedMiniApps();

            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            jsonObject.add("data", jsonElements);
            long proc = System.currentTimeMillis() - start;
            log.info("msisdn|" + msisdn + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "fail");
            jsonObject.add("data", null);
        }
        return jsonObject;
    }

    @RequestMapping(value = "/homepage/function/list/v2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject getFunctionCategoryV2(HttpServletRequest httpServletRequest) {
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        String msisdn = "";
        try {
            msisdn = authService.getUserNameFromHttpRequest(httpServletRequest);

            JsonArray jsonElements;

            if (homeService.isMiniAppReviewer(msisdn)) {
                log.info("is MiniAppReviewer|{}", msisdn);
                jsonElements = homeService.getMiniAppHaveStatusIsApproveInreview();
            } else {
                log.info("is not MiniAppReviewer|{}", msisdn);
                jsonElements = homeService.getApprovedMiniAppsV2();
            }

            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            jsonObject.add("data", jsonElements);
            long proc = System.currentTimeMillis() - start;
            log.info("msisdn|" + msisdn + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "fail");
            jsonObject.add("data", null);
        }
        return jsonObject;
    }

    @RequestMapping(value = "/homepage/clearCache", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> clearCache() {

        try {
            homeService.clearCache();
            log.info("clearCacheHomePage|Success");
        } catch (Exception e) {
            log.error("clearCache|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok("Clear cache success");
    }

    @RequestMapping(value = "/homepage/cutLog", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> cutLogDaily() {
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String logInfo = time + "|CUTLOG|";
        topupLog.info(logInfo);
        selfcareLog.info(logInfo);
        regVasLog.info(logInfo);
        return ResponseEntity.ok("OK");
    }

    @Caching(evict = {
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'banner-home-v2' + ':' + #position + ':' + #page + ':' + #size"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'home-category-items:en'"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'home-category-items:fr'"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'home-category-items:rn'"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'mini-app-by-conditions' + ':1,2:1,3:' + #page + ':' + #size"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'mini-app-by-conditions' + ':2:1,3:' + #page + ':' + #size"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'mini-app-by-conditions' + ':1,2:2:' + #page + ':' + #size"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'mini-app-by-conditions' + ':2:2:' + #page + ':' + #size"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'mini-app-by-conditions' + ':2:1,2,3:' + #page + ':' + #size"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'game-all-v2:' + #page + ':' + #size")
    })
    @RequestMapping(value = "/clear-cache-homepage-v2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> clearCacheHomePageV2(@RequestHeader("revision") String revision,
                                                  @RequestHeader("clientType") String clientType,
                                                  @RequestHeader("Accept-language") String lang,
                                                  @RequestHeader("msisdn") String msisdn,
                                                  @RequestParam(value = "position", required = false) String position,
                                                  @RequestParam("page") Integer page,
                                                  @RequestParam("size") Integer size) {
        try {
            log.info("revision: {} | clientType: {} | Accept-language: {} | msisdn: {} | page: {} | size: {}", revision, clientType, lang, msisdn, page, size);
            return ResponseEntity.ok("Clear all cache homepage v2 success");
        } catch (Exception e) {
            log.error("Exception: {}", e.getMessage(), e);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getMessageJsonObj());
        }
    }

    @RequestMapping(value = "/homepage/category-items", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject categoryItems(@RequestParam("msisdn") String msisdn,
                                    @RequestParam(value = "lang", defaultValue = "rn") String language,
                                    @RequestHeader(required = false, value = "clientType") String clientType,
                                    @RequestHeader(required = false, value = "revision") String revision) {
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        try {
            log.info("msisdn: {} | Start", msisdn);
            JsonArray jsonElements = homeService.getHomePageCategoryItem(language, clientType, revision);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            jsonObject.add("data", jsonElements);
            log.info("msisdn: {} | lang: {} | Exe: {}", msisdn, language, System.currentTimeMillis() - start);

            // write log action
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String logInfo = time + "|" + msisdn + "|HOME-LOGIN";
            homeLogin.info(logInfo);
        } catch (Exception e) {
            log.error("msisdn: {} | Exception: {}", msisdn, e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "fail");
            jsonObject.add("data", null);
        }
        return jsonObject;
    }

    @RequestMapping(value = "/homepage/function/list/v3", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> functionListV3(@RequestHeader("revision") String revision,
                                            @RequestHeader("clientType") String clientType,
                                            @RequestHeader("Accept-language") String lang,
                                            @RequestParam("page") Integer page,
                                            @RequestParam("size") Integer size,
                                            HttpServletRequest request) {
        try {
            String msisdn = authService.getUserNameFromHttpRequest(request);

            log.info("revision: {} | clientType: {} | Accept-language: {} | msisdn: {} | page: {} | size: {}", revision, clientType, lang, msisdn, page, size);

            Map<String, Object> result = new HashMap<>();
            if (homeService.isMiniAppReviewer(msisdn)) {
                result = homeService.getMiniAppsByConditions(Arrays.asList("1", "2"), Arrays.asList("1", "3"), null, page, size);
            } else {
                result = homeService.getMiniAppsByConditions(Arrays.asList("2"), Arrays.asList("1", "3"), null, page, size);
            }

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Exception: {}", e.getMessage(), e);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getMessageJsonObj());
        }
    }

    @RequestMapping(value = "/homepage/game-zone", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> gameZone(@RequestHeader("revision") String revision,
                                      @RequestHeader("clientType") String clientType,
                                      @RequestHeader("Accept-language") String lang,
                                      @RequestParam("page") Integer page,
                                      @RequestParam("size") Integer size,
                                      HttpServletRequest request) {
        try {
            String msisdn = authService.getUserNameFromHttpRequest(request);

            log.info("revision: {} | clientType: {} | Accept-language: {} | msisdn: {} | page: {} | size: {}", revision, clientType, lang, msisdn, page, size);

            Map<String, Object> result = new HashMap<>();
            if (homeService.isMiniAppReviewer(msisdn)) {
                result = homeService.getMiniAppsByConditions(Arrays.asList("1", "2"), Arrays.asList("2"), Arrays.asList(6L, 10005L), page, size);
            } else {
                result = homeService.getMiniAppsByConditions(Arrays.asList("2"), Arrays.asList("2"), Arrays.asList(6L, 10005L), page, size);
            }

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Exception: {}", e.getMessage(), e);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getMessageJsonObj());
        }
    }
}
