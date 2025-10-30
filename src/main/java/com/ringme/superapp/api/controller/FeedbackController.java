package com.ringme.superapp.api.controller;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.utils.ReengCode;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/user/feedback")
public class FeedbackController {

    private static final Logger logger = LogManager.getLogger(FeedbackController.class);

    private static final String LOG_PREFIX = "[FEEDBACK]";

    @Autowired
    private UsersDao usersDao;
    @Autowired
    AuthenticationService authService;
    /*
     * sub, get info game
     */
    @RequestMapping(value = "/send", method = {RequestMethod.POST}, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> startSub(
                                                    //
                                                    @RequestParam("content") String content, //
                                                    @RequestParam("images") String images, //
                                                    //
                                                    @RequestParam(value = "version_app", required = false, defaultValue = "") String versionApp, //
                                                    @RequestParam(value = "device_os", required = false, defaultValue = "") String deviceOS, //
                                                    @RequestParam(value = "device_name", required = false, defaultValue = "") String deviceName, //
                                                    //
                                                    @RequestParam("clientType") String clientType, //
                                                    @RequestParam("revision") String revision, //
                                                    @RequestParam("timestamp") long timestamp, //
                                                    @RequestParam(required = false, value = "security") String security, //
                                                    HttpServletRequest request) {
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String logPrefix = LOG_PREFIX + "|SUB" + "|msisdn=" + msisdn;
        logger.info(logPrefix + "|timestamp=" + timestamp + "|security=" + security + "|Content|" + content + "|Image|" + images + "|ClientType|" + clientType + "|Revision|" + revision);
        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();

            int result = usersDao.insertUserFeedback(msisdn, content, images, clientType, revision, versionApp, deviceOS,
                    deviceName);
            if (result != 1) {
                rsJson.addProperty("code", 201);
                rsJson.addProperty("desc", "save log fail");
                rsJson.addProperty("errorCode", 201);
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(logPrefix + "|timestamp=" + timestamp+"|Response|"+rsJson + "|ExecuteTime|" + proc);

        return ResponseEntity.ok(rsJson);
    }

}
