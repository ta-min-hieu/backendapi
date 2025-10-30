package com.ringme.superapp.api.controller;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.BannerService;
import com.ringme.superapp.api.service.MyTelemorService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.ReengCode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RequestMapping("/banner")
@Controller
public class BannerController {
    private static final Logger logger = LogManager.getLogger("BannerController");

    @Autowired
    private MyTelemorService myTelemorServiceService;
    @Autowired
    private BannerService bannerService;
    @Autowired
    private RedisService redisService;
    @Autowired
    AuthenticationService authService;

    @RequestMapping(value = "/list", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> listBanner(@RequestParam("clientType") String clientType,
                                        @RequestParam("revision") String revision,
                                        @RequestParam("position") String position,
                                        HttpServletRequest request,
                                        @RequestParam(value = "clear", required = false, defaultValue = "false") boolean clear

    ) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String logPrefix = "getListBanner|msisdn=" + msisdn;
        try {
            long start = System.currentTimeMillis();
            String ipClient = request.getHeader("X-Forwarded-For");
            JsonObject result = myTelemorServiceService.getBanner(msisdn, revision, clientType, position, clear, ipClient);
            long proc = System.currentTimeMillis() - start;
            logger.info(logPrefix + "|ExecuteTime|" + proc);
            return ResponseEntity.ok(result);
        } catch (Exception ex) {
            logger.error(String.format("listBanner|EXCEPTION|%s|%s", msisdn, position), ex);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }
    }

    @RequestMapping(value = "/list/v2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> listBannerV2(@RequestParam("clientType") String clientType,
                                          @RequestParam("revision") String revision,
                                          @RequestParam("position") String position,
                                          HttpServletRequest request,
                                          @RequestParam(value = "clear", required = false, defaultValue = "false") boolean clear

    ) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String logPrefix = "getListBannerV2|msisdn=" + msisdn;
        JsonObject result = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            if (clientType.equalsIgnoreCase("ANDROID")) {
                String ipClient = request.getHeader("X-Forwarded-For");
                result = myTelemorServiceService.getBannerV2(msisdn, revision, clientType, position, clear, ipClient);
            } else {
                JsonObject jobResult = ReengCode.SUCCESSFUL.getOtpJsonObj();
                jobResult.addProperty("result", "");
                result = jobResult;
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(logPrefix + "|ExecuteTime|" + proc);
            return ResponseEntity.ok(result);
        } catch (Exception ex) {
            logger.error(String.format("getListBannerV2|EXCEPTION|%s|%s", msisdn, position), ex);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }
    }

    @RequestMapping(value = "/listbannerhome", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> listBannerHome(@RequestParam("clientType") String clientType,
                                            @RequestParam("revision") String revision,
                                            @RequestParam("position") String position,
                                            HttpServletRequest request,
                                            @RequestParam(value = "clear", required = false, defaultValue = "false") boolean clear

    ) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String logPrefix = "getListBannerHome|msisdn=" + msisdn;
        try {
            long start = System.currentTimeMillis();
            JsonObject result = bannerService.getBannerHome(msisdn, position);
            long proc = System.currentTimeMillis() - start;
            logger.info(logPrefix + "|ExecuteTime|" + proc);
            return ResponseEntity.ok(result);
        } catch (Exception ex) {
            logger.error(String.format("listbannerhome|EXCEPTION|%s|%s", msisdn, position), ex);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }
    }

    @RequestMapping(value = "/list-banner-home-v2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> listBannerHomeV2(@RequestHeader("revision") String revision,
                                                @RequestHeader("clientType") String clientType,
                                                @RequestHeader("Accept-language") String lang,
                                                HttpServletRequest request,
                                                @RequestParam(value = "position", required = false) String position,
                                                @RequestParam("page") Integer page,
                                                @RequestParam("size") Integer size) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            String logPrefix = "getListBannerHome|msisdn=" + msisdn;
            logger.info("{}|revision: {} | clientType: {} | Accept-language: {} | msisdn: {} | position: {} | page: {} | size: {}", logPrefix, revision, clientType, lang, msisdn, position, page, size);
            Map<String, Object> result = bannerService.getBannerHomeV2(msisdn, position, page, size);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Exception: {}", e.getMessage(), e);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getMessageJsonObj());
        }
    }

    @RequestMapping(value = "/clearCache", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> clearCacheBanner(
    ) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            redisService.getRedisUICluster().delete("listBanner:flash10");
            redisService.getRedisUICluster().delete("ListBanner:BannerHome");
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "clear cache success");
            long proc = System.currentTimeMillis() - start;
            logger.info("clearCacheBanner|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("clearCacheBanner|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 404);
            jsonObject.addProperty("message", "clear cache fail");
        }
        return ResponseEntity.ok(jsonObject);
    }
}
